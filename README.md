# ClubConnect FSS

Le réseau des clubs de la Faculté des Sciences de Sfax : les clubs publient leurs événements, **une salle n'est jamais réservée deux fois sur le même créneau**, et les étudiants gagnent des points en faisant scanner leur **QR code** à l'entrée.

Un seul projet sert aux deux mini-projets de LSI3 (2026-2027) :
- **Partie 1, DAR** (applications réparties) : RMI, JMS, JNDI, borne de scan, moniteur JMS.
- **Partie 2, SOA** (services web) : XML/XSD/XPath, SOAP, REST.

![Java 17](https://img.shields.io/badge/Java-17-orange) ![Tomcat 10.1](https://img.shields.io/badge/Tomcat-10.1-yellow) ![RMI](https://img.shields.io/badge/RMI-JNDI-green) ![JMS](https://img.shields.io/badge/JMS-ActiveMQ-red) ![SOAP](https://img.shields.io/badge/SOAP-JAX--WS-blue) ![REST](https://img.shields.io/badge/REST-Jersey-blue) ![MySQL 8](https://img.shields.io/badge/MySQL-8-informational)

## Captures

| Partie | Dossier |
|---|---|
| DAR (RMI, JMS, synchronisation) | [docs/captures/dar](docs/captures/dar) |
| SOA (XML, SOAP, REST) | [docs/captures/soa](docs/captures/soa), requêtes SoapUI dans [docs/soapui](docs/soapui) |
| Interface web | [docs/captures/interface](docs/captures/interface) |

## Architecture en bref

```
 Navigateur (PC / téléphone) ──REST JSON──►┐
 SoapUI / client SOAP ────────SOAP/WSDL───►┤  Tomcat 10.1 (clubconnect.war)
 Borne de scan (Swing) ───────RMI + JNDI──►┤   REST │ SOAP │ RMI  ──► couche métier ──► MySQL 8
                                           │                              │ publie
 Moniteur JMS (Swing) ◄── abonné durable ── ActiveMQ : topic clubconnect.notifications
```

Cinq processus séparés : Tomcat, MySQL, ActiveMQ, la borne de scan et le moniteur JMS. REST, SOAP et RMI sont trois portes vers **la même couche métier** (`fss.clubconnect.metier`).

---

# Partie 1 : DAR (RMI, JMS, JNDI)

### RMI : la borne de scan
La borne est une application Swing qui tourne dans **une autre JVM**. Elle appelle à distance `ClubService.scannerPresence(jeton, evenementId, qr)` exposé par Tomcat (registre RMI sur le port 1099). Le contrat partagé est l'interface du module `clubconnect-rmi-api`. Réponses : `OK` (+10 points), `DEJA_PRESENT`, `QR_INVALIDE` (QR de plus de 60 s)…

![Borne de scan RMI](docs/captures/dar/rmi-borne-scan.png)

### JNDI : aucune adresse écrite dans le code
La borne trouve le service RMI par un `lookup` JNDI, et le serveur et le moniteur trouvent ActiveMQ par JNDI. Les adresses sont dans deux fichiers : `jndi-rmi.properties` (`rmi://localhost:1099`) et `jndi-jms.properties` (`tcp://localhost:61616`). Pour un autre PC, on change seulement ces fichiers. La barre du bas de la borne (capture ci-dessus) montre la connexion `rmi://localhost:1099`.

### JMS : les notifications
Quand un événement est créé ou annulé, ou qu'un étudiant gagne des points ou un badge, le serveur publie un message JSON sur le topic `clubconnect.notifications` (ActiveMQ). Les abonnés le reçoivent sans que l'émetteur les connaisse.

![Console ActiveMQ](docs/captures/dar/jms-console-activemq.png)

### Moniteur JMS : abonné durable
Application Swing séparée, abonnée **durable** au topic : si elle est fermée puis relancée, elle reçoit les messages manqués. Un sélecteur JMS permet de filtrer (ex. `etudiantId = 0 OR etudiantId = 7`).

![Moniteur JMS](docs/captures/dar/jms-moniteur.png)

### Threads et synchronisation
50 réservations simultanées de la même salle (50 threads) : **1 succès, 49 conflits**, aucune double réservation (verrou en base + transaction + `synchronized`).

![Test de charge](docs/captures/dar/synchronisation-50-threads.png)

---

# Partie 2 : SOA (XML, SOAP, REST)

### XML, XSD et XPath
`xml/planning.xml` est validé par `xml/planning.xsd` (types, énumérations, clés). Le fichier `planning-invalide.xml` donne 9 erreurs avec ligne et colonne. Des requêtes XPath interrogent le planning, et JAXB transforme un objet Java en XML et inversement. L'API sert aussi `/api/planning.xml`, conforme au XSD.

![Validation XSD et XPath](docs/captures/soa/xml-xsd-xpath-1.png)
![JAXB](docs/captures/soa/xml-xsd-xpath-2.png)

### SOAP (JAX-WS + JAXB)
Service `SalleService` pour un système externe (ex. la scolarité). Contrat WSDL : `http://localhost:8080/clubconnect/ws/salles?wsdl`. Opérations : `getSalles()`, `verifierDisponibilite(salleId, debut, fin)`, `reserverSalle(demande)`. Une erreur renvoie un **SOAP Fault typé** (`CONFLIT`, `INTROUVABLE`, `DONNEE_INVALIDE`). Les requêtes SoapUI sont dans [`docs/soapui`](docs/soapui).

| WSDL | XSD généré par JAXB |
|---|---|
| ![WSDL](docs/captures/soa/soap-wsdl.png) | ![XSD](docs/captures/soa/soap-xsd.png) |

| Réservation réussie (SoapUI) | Même créneau : SOAP Fault `CONFLIT` |
|---|---|
| ![SOAP OK](docs/captures/soa/soap-reservation-ok.png) | ![SOAP Fault](docs/captures/soa/soap-fault-conflit.png) |

Client Java généré par `wsimport` (`clients/soap-client`) :

![Client SOAP](docs/captures/soa/soap-client-wsimport.png)

### REST avec base de données (Jersey + JPA + MySQL)
API JSON sous `http://localhost:8080/clubconnect/api`, utilisée par l'interface web. CRUD complet sur `/clubs`, `/salles`, `/evenements` (GET, POST 201, PUT, DELETE 204), connexion par jeton JWT, erreurs avec le bon code HTTP (400, 401, 403, 404, **409 conflit**). Le script `scripts/tests-api.sh` fait 21 vérifications.

![Tests REST](docs/captures/soa/rest-tests-crud.png)
![Conflit 409 dans l'interface](docs/captures/soa/rest-web-conflit-409.png)

### Tester les services web (SoapUI et Postman)
Tomcat doit être démarré (voir *Installation* plus bas).

**SOAP avec SoapUI** : *File → New SOAP Project*, coller le WSDL `http://localhost:8080/clubconnect/ws/salles?wsdl`, puis remplacer le corps de chaque requête par un fichier de [`docs/soapui`](docs/soapui) :

| Fichier | Résultat attendu |
|---|---|
| `01-getSalles.xml` | liste des salles |
| `02-verifierDisponibilite.xml` | `true` ou `false` |
| `03-reserverSalle.xml` | 1er envoi : réservation créée ; 2e envoi : SOAP Fault `CONFLIT` |
| `04-reserverSalle-invalide.xml` | SOAP Fault `DONNEE_INVALIDE` |
| `05-reserverSalle-introuvable.xml` | SOAP Fault `INTROUVABLE` |

**REST avec Postman** (base `http://localhost:8080/clubconnect/api`, corps en *raw → JSON*) :

| Requête | Corps / en-tête | Réponse attendue |
|---|---|---|
| `POST /auth/login` | `{"nom":"officer.dev","motDePasse":"officer123"}` | 200 + `jeton` |
| `GET /clubs`, `GET /salles`, `GET /evenements` | | 200 + liste JSON |
| `POST /salles` | en-tête `Authorization: Bearer <jeton>`, `{"nom":"Labo 9","capacite":30,"type":"LABO"}` | 201 |
| `PUT /salles/{id}` puis `DELETE /salles/{id}` | même en-tête | 200 puis 204 |
| `POST /clubs` sans en-tête | `{"nom":"Club test"}` | 401 |
| `POST /salles` avec un nom déjà pris | en-tête, `{"nom":"Amphi A","capacite":10}` | 409 |
| `GET /salles/9999` | | 404 |
| `GET /planning.xml` | | XML conforme à `planning.xsd` |

Les mêmes vérifications sont automatisées dans `scripts/tests-api.sh` (21 tests, capture ci-dessus).

### Interface graphique (web)
Interface web adaptative (PC et téléphone) : événements, salles, QR de l'étudiant, scanner, classement. Autres captures : [`docs/captures/interface`](docs/captures/interface).

### Lien entre services web et applications réparties
| | RMI (borne) | SOAP | REST |
|---|---|---|---|
| Contrat | interface Java | WSDL + XSD | URI + JSON |
| Client | stub obtenu par JNDI | proxy `wsimport` | `fetch` du navigateur |
| Transport | JRMP, objets Java | HTTP + XML | HTTP + JSON |
| Erreur | statut `ResultatScan` | SOAP Fault | code HTTP |
| Langages | Java seulement | tous | tous |

---

# Installation et déploiement dans Tomcat

**Il faut** : JDK 17, Maven, Docker Desktop, Tomcat 10.1 (zip dézippé, par exemple dans `C:\tomcat`).

**1. Démarrer MySQL et ActiveMQ** (dans le dossier du projet) :
```powershell
docker compose up -d
```
MySQL écoute sur le port **3307** du PC (la base et les données de test sont créées au premier démarrage). Console ActiveMQ : http://localhost:8161/admin (admin / admin).

**2. Compiler** avec le JDK 17 (si `java -version` affiche 1.8, changer `JAVA_HOME` pour cette fenêtre) :
```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\openjdk-17.0.2"
```
```powershell
mvn clean install
```

**3. Copier deux fichiers dans Tomcat** :

| Fichier du projet | À copier dans | Rôle |
|---|---|---|
| `clubconnect-web\target\clubconnect.war` | `C:\tomcat\webapps\` | l'application |
| `tomcat\setenv.bat` | `C:\tomcat\bin\` | base MySQL (3307), secret, JDK 17 |

```powershell
Copy-Item clubconnect-web\target\clubconnect.war C:\tomcat\webapps\
```
```powershell
Copy-Item tomcat\setenv.bat C:\tomcat\bin\
```

**4. Démarrer Tomcat** :
```powershell
C:\tomcat\bin\startup.bat
```
Une fenêtre Tomcat s'ouvre ; attendre `RMI : ClubService publié` et `Abonné durable JMS connecté`. Ouvrir **http://localhost:8080/clubconnect/**. Pour arrêter : `C:\tomcat\bin\shutdown.bat`.

**5. Lancer les clients** (chacun dans sa fenêtre) :
```powershell
java -jar clients\borne-scan\target\borne-scan.jar
```
```powershell
java -jar clients\moniteur-jms\target\moniteur-jms.jar
```
```powershell
java -jar clients\soap-client\target\soap-client.jar
```

Remise à zéro de la base : `docker exec -i clubconnect-mysql mysql -uroot -proot < db/schema.sql` (dans Git Bash).

## Comptes de test

| Nom | Mot de passe | Rôle |
|---|---|---|
| `officer.ieee`, `officer.dev` | `officer123` | Officer (crée les événements, scanne) |
| `ahmed`, `omar`, `yassine`, `mariem`, `nour`, `lina`, `fares`, `salma` | `etudiant123` | Étudiant |

**Démo rapide** : `ahmed` ouvre *Mon QR* sur le téléphone ; `officer.dev` se connecte dans la borne et colle le code du QR → `OK`, +10 points, badge *Nouveau*, notification dans le moniteur JMS. Un 2e scan donne `DEJA_PRESENT`. L'événement n°1 est toujours en cours pour pouvoir scanner tout de suite.

## Structure du dépôt

```
clubconnect-rmi-api/   interface RMI partagée (serveur + borne)
clubconnect-web/       WAR Tomcat : métier, REST, SOAP, RMI, JMS, XML, interface web
clients/               borne-scan (RMI), moniteur-jms (JMS), soap-client (wsimport)
db/schema.sql          base + données de test
xml/                   planning.xml, planning.xsd, planning-invalide.xml
tomcat/                setenv.bat / setenv.sh, HTTPS
docs/captures/         captures : dar/, soa/, interface/
scripts/tests-api.sh   tests REST
```

## Répartition du travail

Binôme LSI3 : **Omar Abdelkefi** ([@abdelkefiomar2025-oss](https://github.com/abdelkefiomar2025-oss)) et **Ahmed Karray** ([@AhmedKa98](https://github.com/AhmedKa98)).

| Membre | Partie | Contenu |
|---|---|---|
| Omar | A : métier, données, RMI, XML | couche métier et base MySQL (JPA, schéma, données de test), service RMI + JNDI et borne de scan, threads et synchronisation (test 50 threads), XML / XSD / XPath / JAXB |
| Ahmed | B : JMS, services web, interface | notifications JMS (ActiveMQ, JNDI) et moniteur JMS abonné durable, API REST (Jersey, JWT, codes HTTP), service SOAP (WSDL, SOAP Fault, client `wsimport`), interface web |
| Les deux | | tests, captures, vidéo DAR, README |
