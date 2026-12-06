-- =====================================================================
-- ClubConnect FSS : création de la base MySQL 8 + jeu de données de test
-- Usage : mysql -u root -p < db/schema.sql
--         (docker compose up le joue automatiquement au premier démarrage)
-- =====================================================================
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS clubconnect CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE clubconnect;

DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS badge_obtenu;
DROP TABLE IF EXISTS presence;
DROP TABLE IF EXISTS evenement;
DROP TABLE IF EXISTS utilisateur;
DROP TABLE IF EXISTS salle;
DROP TABLE IF EXISTS club;

CREATE TABLE club (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  nom         VARCHAR(80)  NOT NULL,
  description VARCHAR(500),
  CONSTRAINT uk_club_nom UNIQUE (nom)
) ENGINE=InnoDB;

CREATE TABLE salle (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  nom         VARCHAR(80) NOT NULL,
  capacite    INT         NOT NULL,
  type        VARCHAR(20) NOT NULL DEFAULT 'SALLE_TD',
  equipements VARCHAR(255),
  CONSTRAINT uk_salle_nom UNIQUE (nom),
  CONSTRAINT ck_salle_capacite CHECK (capacite > 0 AND capacite <= 1000),
  CONSTRAINT ck_salle_type CHECK (type IN ('AMPHI', 'SALLE_TD', 'LABO', 'SALLE_REUNION'))
) ENGINE=InnoDB;

-- mot_de_passe : PBKDF2-HMAC-SHA256 avec sel (format pbkdf2$iterations$sel$hache), jamais en clair
CREATE TABLE utilisateur (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  nom          VARCHAR(50)  NOT NULL,
  mot_de_passe VARCHAR(200) NOT NULL,
  role         VARCHAR(10)  NOT NULL,
  points       INT          NOT NULL DEFAULT 0,
  nb_presences INT          NOT NULL DEFAULT 0,
  CONSTRAINT uk_utilisateur_nom UNIQUE (nom),
  CONSTRAINT ck_utilisateur_role CHECK (role IN ('ETUDIANT', 'OFFICER'))
) ENGINE=InnoDB;

CREATE TABLE evenement (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  titre       VARCHAR(120) NOT NULL,
  description VARCHAR(1000),
  club_id     INT          NOT NULL,
  salle_id    INT          NOT NULL,
  debut       DATETIME(6)  NOT NULL,
  fin         DATETIME(6)  NOT NULL,
  capacite    INT          NOT NULL,
  CONSTRAINT fk_evenement_club  FOREIGN KEY (club_id)  REFERENCES club (id),
  CONSTRAINT fk_evenement_salle FOREIGN KEY (salle_id) REFERENCES salle (id),
  CONSTRAINT ck_evenement_creneau  CHECK (fin > debut),
  CONSTRAINT ck_evenement_capacite CHECK (capacite > 0),
  INDEX idx_evt_salle_creneau (salle_id, debut, fin)
) ENGINE=InnoDB;

CREATE TABLE presence (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  evenement_id INT         NOT NULL,
  etudiant_id  INT         NOT NULL,
  officer_id   INT         NOT NULL,
  scanne_le    DATETIME(6) NOT NULL,
  CONSTRAINT fk_presence_evenement FOREIGN KEY (evenement_id) REFERENCES evenement (id),
  CONSTRAINT fk_presence_etudiant  FOREIGN KEY (etudiant_id)  REFERENCES utilisateur (id),
  CONSTRAINT fk_presence_officer   FOREIGN KEY (officer_id)   REFERENCES utilisateur (id),
  -- un étudiant n'est compté qu'une fois par événement, même si deux bornes scannent en même temps
  CONSTRAINT uk_presence UNIQUE (evenement_id, etudiant_id)
) ENGINE=InnoDB;

CREATE TABLE badge_obtenu (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  etudiant_id INT         NOT NULL,
  badge       VARCHAR(30) NOT NULL,
  obtenu_le   DATETIME(6) NOT NULL,
  CONSTRAINT fk_badge_etudiant FOREIGN KEY (etudiant_id) REFERENCES utilisateur (id),
  CONSTRAINT uk_badge UNIQUE (etudiant_id, badge)
) ENGINE=InnoDB;

-- etudiant_id = 0 : notification pour tout le monde (pas de clé étrangère)
CREATE TABLE notification (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  etudiant_id INT          NOT NULL,
  type        VARCHAR(30)  NOT NULL,
  message     VARCHAR(500) NOT NULL,
  cree_le     DATETIME(6)  NOT NULL,
  INDEX idx_notif_etudiant (etudiant_id, id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Jeu de test : 3 clubs, 4 salles, 6 événements, 2 officers, 8 étudiants
-- Mots de passe : officers = officer123, étudiants = etudiant123
-- ---------------------------------------------------------------------
INSERT INTO club (nom, description) VALUES
  ('Club IEEE FSS', 'Branche étudiante IEEE : conférences et ateliers techniques'),
  ('Club Développeurs FSS', 'Programmation, hackathons et projets open source'),
  ('Club Échecs', 'Tournois et initiation aux échecs');

INSERT INTO salle (nom, capacite, type, equipements) VALUES
  ('Amphi A', 200, 'AMPHI', 'Vidéoprojecteur, sonorisation'),
  ('Salle TD 12', 40, 'SALLE_TD', 'Tableau blanc'),
  ('Labo Info 3', 24, 'LABO', '24 PC, vidéoprojecteur'),
  ('Salle des clubs', 15, 'SALLE_REUNION', NULL);

INSERT INTO utilisateur (nom, mot_de_passe, role, points, nb_presences) VALUES
  ('officer.ieee', 'pbkdf2$120000$Uytx56dFxMr4jfVOlFuzIw==$/iWGwOazGSD7Xav0Zh7IdErv5KMS48lvWIhfL1W1jng=', 'OFFICER', 0, 0),
  ('officer.dev', 'pbkdf2$120000$GQMhaxIaBENkfEhfGQE6lg==$/r8WlZE10Co8SiFNcBu2fNndPXXtBqIX33gWqljO9Xg=', 'OFFICER', 0, 0),
  ('yassine', 'pbkdf2$120000$9es5fLnJTuAPlh6TX2pN4g==$DnH+3JEWLqjznxZj+2hvP9FYylksTZy2aiMK7So8/08=', 'ETUDIANT', 40, 4),
  ('mariem', 'pbkdf2$120000$JY7X/UCRt7QqYKiWfDVM1w==$trkXKr3K86W+Mg6pcoXTE9z7+TeDeVTxLmppEL3zP0Q=', 'ETUDIANT', 60, 6),
  ('omar', 'pbkdf2$120000$jjg7A9JGJpkqhwfgG4PUdw==$gofudHLz5Zf6qExzH/MkTnZzkDLqpdRfX23REtEujGA=', 'ETUDIANT', 20, 2),
  ('nour', 'pbkdf2$120000$TqIY/iuaJ3bLUxuPS6EFfQ==$aU5E/8lU+dNRw7JipMIt6ElauirSuRY/tQvyZeAoQ1A=', 'ETUDIANT', 10, 1),
  ('ahmed', 'pbkdf2$120000$MHsBxWhuTKLUO4rjG4nNTg==$vDFmXdu71PuvPsIhedFALmLULd43P99+g1/5qbc6sK4=', 'ETUDIANT', 0, 0),
  ('lina', 'pbkdf2$120000$wXyo3Vwb6HVur0Knnnv6Pw==$/6GoBjaZblWMOBiLyd5W6uoPv6Y39Mk86dJgHWgg+kA=', 'ETUDIANT', 30, 3),
  ('fares', 'pbkdf2$120000$XxjdfjTcW3irBPBs5nTsHA==$foM5bS5kGzf/X/wfcINYTuyOYT5qQl440rW8OrMQDIo=', 'ETUDIANT', 0, 0),
  ('salma', 'pbkdf2$120000$PFedZHicb5EAFWzu36FNmA==$0+J4ESNDM+qNVtSInH+cH0Xq4mKBNEWuun5NG8GIUig=', 'ETUDIANT', 50, 5);

-- Dates relatives à NOW() : la démo fonctionne quel que soit le jour.
-- L'événement 1 est « en cours » (large fenêtre) pour pouvoir scanner tout de suite.
INSERT INTO evenement (titre, description, club_id, salle_id, debut, fin, capacite) VALUES
  ('Démo ClubConnect : scan en direct', 'Événement en cours pour tester le scan de présence', 2, 2,
     DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_ADD(NOW(), INTERVAL 6 HOUR), 40),
  ('Conférence IA générative', 'Les grands modèles de langage expliqués aux étudiants', 1, 1,
     DATE_ADD(DATE(NOW()), INTERVAL '1 14' DAY_HOUR), DATE_ADD(DATE(NOW()), INTERVAL '1 16' DAY_HOUR), 180),
  ('Atelier Git et GitHub', 'Branches, pull requests et revues de code', 2, 3,
     DATE_ADD(DATE(NOW()), INTERVAL '1 10' DAY_HOUR), DATE_ADD(DATE(NOW()), INTERVAL '1 12' DAY_HOUR), 24),
  ('Tournoi d''échecs', 'Tournoi en rondes suisses, 5 rondes', 3, 2,
     DATE_ADD(DATE(NOW()), INTERVAL '2 09' DAY_HOUR), DATE_ADD(DATE(NOW()), INTERVAL '2 13' DAY_HOUR), 32),
  ('Hackathon de nuit', 'Construire une appli en 5 heures', 2, 3,
     DATE_ADD(DATE(NOW()), INTERVAL '2 18' DAY_HOUR), DATE_ADD(DATE(NOW()), INTERVAL '2 23' DAY_HOUR), 20),
  ('Réunion du bureau IEEE', 'Préparation du programme du semestre', 1, 4,
     DATE_ADD(DATE(NOW()), INTERVAL '3 12' DAY_HOUR), DATE_ADD(DATE(NOW()), INTERVAL '3 13' DAY_HOUR), 12);

-- Badges cohérents avec nb_presences du jeu de test
INSERT INTO badge_obtenu (etudiant_id, badge, obtenu_le)
  SELECT id, 'Nouveau', NOW() FROM utilisateur WHERE role = 'ETUDIANT' AND nb_presences >= 1;
INSERT INTO badge_obtenu (etudiant_id, badge, obtenu_le)
  SELECT id, 'Régulier', NOW() FROM utilisateur WHERE role = 'ETUDIANT' AND nb_presences >= 5;
