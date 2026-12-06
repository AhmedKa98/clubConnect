package fss.clubconnect.metier;

import fss.clubconnect.dao.ClubDao;
import fss.clubconnect.dao.EvenementDao;
import fss.clubconnect.dao.JpaUtil;
import fss.clubconnect.dao.PresenceDao;
import fss.clubconnect.dao.SalleDao;
import fss.clubconnect.model.Club;
import fss.clubconnect.model.Evenement;
import fss.clubconnect.model.Salle;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Événements et réservation des salles.
 * <p>
 * Règle de non-conflit : deux créneaux d'une salle se chevauchent si debut1 &lt; fin2 et debut2 &lt; fin1.
 * La vérification et l'écriture se font dans la même transaction, après un verrou
 * pessimiste sur la ligne de la salle (SELECT ... FOR UPDATE). Le bloc synchronized évite
 * en plus que les threads d'un même Tomcat s'attendent tous sur la base.
 * Le verrou en base protège aussi le cas de deux processus différents.
 */
public class EvenementMetier {

    private static final Object VERROU_RESERVATION = new Object();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    public List<Evenement> lister(Integer clubId, LocalDate date) {
        return JpaUtil.lire(em -> new EvenementDao(em).chercher(clubId, date));
    }

    public Evenement trouver(int id) {
        Evenement e = JpaUtil.lire(em -> new EvenementDao(em).parId(id));
        if (e == null) throw new RessourceIntrouvableException("Événement " + id + " introuvable");
        return e;
    }

    /** Vrai si la salle est libre sur [debut, fin[. */
    public boolean verifierDisponibilite(int salleId, LocalDateTime debut, LocalDateTime fin) {
        validerCreneau(debut, fin);
        return JpaUtil.lire(em -> {
            if (new SalleDao(em).parId(salleId) == null) {
                throw new RessourceIntrouvableException("Salle " + salleId + " introuvable");
            }
            return new EvenementDao(em).nbChevauchements(salleId, debut, fin, null) == 0;
        });
    }

    public Evenement creer(EvenementSaisie s) {
        Evenement cree;
        synchronized (VERROU_RESERVATION) {
            cree = JpaUtil.tx(em -> {
                Evenement e = new Evenement();
                remplir(em, e, s, null);
                new EvenementDao(em).ajouter(e);
                return e;
            });
        }
        Notifications.publier(Notifieur.NOUVEL_EVENEMENT, 0, "Nouvel événement : « " + cree.getTitre() + " » par "
                + cree.getClub().getNom() + ", le " + FMT.format(cree.getDebut()) + " en " + cree.getSalle().getNom());
        return cree;
    }

    public Evenement modifier(int id, EvenementSaisie s) {
        synchronized (VERROU_RESERVATION) {
            return JpaUtil.tx(em -> {
                Evenement e = new EvenementDao(em).parId(id);
                if (e == null) throw new RessourceIntrouvableException("Événement " + id + " introuvable");
                remplir(em, e, s, id);
                return e;
            });
        }
    }

    /** Annule l'événement : les étudiants déjà scannés reçoivent une notification ANNULATION. */
    public void supprimer(int id) {
        record Annule(String titre, List<Integer> presents) { }
        Annule a = JpaUtil.tx(em -> {
            EvenementDao dao = new EvenementDao(em);
            Evenement e = dao.parId(id);
            if (e == null) throw new RessourceIntrouvableException("Événement " + id + " introuvable");
            PresenceDao presences = new PresenceDao(em);
            List<Integer> presents = presences.etudiantsPresents(id);
            presences.supprimerPourEvenement(id);
            dao.supprimer(e);
            return new Annule(e.getTitre(), presents);
        });
        Notifications.publier(Notifieur.ANNULATION, 0, "Événement annulé : « " + a.titre() + " »");
        for (int etudiant : a.presents()) {
            Notifications.publier(Notifieur.ANNULATION, etudiant,
                    "« " + a.titre() + " » est annulé. Vos points sont conservés.");
        }
    }

    private static void validerCreneau(LocalDateTime debut, LocalDateTime fin) {
        Valider.requis(debut, "debut");
        Valider.requis(fin, "fin");
        if (!fin.isAfter(debut)) {
            throw new DonneeInvalideException("La fin doit être postérieure au début");
        }
    }

    private static void remplir(EntityManager em, Evenement e, EvenementSaisie s, Integer saufId) {
        Valider.requis(s, "evenement");
        String titre = Valider.texte(s.titre, "titre", 2, 120);
        Valider.requis(s.clubId, "clubId");
        Valider.requis(s.salleId, "salleId");
        validerCreneau(s.debut, s.fin);
        Club club = new ClubDao(em).parId(s.clubId);
        if (club == null) throw new RessourceIntrouvableException("Club " + s.clubId + " introuvable");
        // verrou pessimiste : une seule transaction à la fois vérifie et réserve cette salle
        Salle salle = new SalleDao(em).parIdVerrouillee(s.salleId);
        if (salle == null) throw new RessourceIntrouvableException("Salle " + s.salleId + " introuvable");
        int capacite = s.capacite == null ? salle.getCapacite() : s.capacite;
        if (capacite <= 0) throw new DonneeInvalideException("La capacité doit être positive");
        if (capacite > salle.getCapacite()) {
            throw new DonneeInvalideException("Capacité " + capacite + " supérieure à celle de la salle (" + salle.getCapacite() + ")");
        }
        if (new EvenementDao(em).nbChevauchements(salle.getId(), s.debut, s.fin, saufId) > 0) {
            throw new ConflitSalleException("La salle « " + salle.getNom() + " » est déjà réservée entre "
                    + FMT.format(s.debut) + " et " + FMT.format(s.fin));
        }
        e.setTitre(titre);
        e.setDescription(s.description);
        e.setClub(club);
        e.setSalle(salle);
        e.setDebut(s.debut);
        e.setFin(s.fin);
        e.setCapacite(capacite);
    }
}
