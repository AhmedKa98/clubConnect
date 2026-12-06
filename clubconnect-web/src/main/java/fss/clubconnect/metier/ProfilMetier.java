package fss.clubconnect.metier;

import fss.clubconnect.dao.JpaUtil;
import fss.clubconnect.dao.NotificationDao;
import fss.clubconnect.dao.UtilisateurDao;
import fss.clubconnect.model.BadgeObtenu;
import fss.clubconnect.model.Notification;
import fss.clubconnect.model.Utilisateur;

import java.util.List;

/** Profil, classement et notifications de l'utilisateur connecté. */
public class ProfilMetier {

    public record Profil(Utilisateur utilisateur, List<String> badges, long rang) { }

    public record LigneClassement(long rang, int id, String nom, int points, int presences) { }

    public record Classement(List<LigneClassement> top, LigneClassement moi) { }

    public Profil profil(int id) {
        return JpaUtil.lire(em -> {
            UtilisateurDao dao = new UtilisateurDao(em);
            Utilisateur u = dao.parId(id);
            if (u == null) throw new RessourceIntrouvableException("Utilisateur " + id + " introuvable");
            List<String> badges = dao.badges(id).stream().map(BadgeObtenu::getBadge).toList();
            return new Profil(u, badges, dao.rang(u.getPoints()));
        });
    }

    /** Top 10 et, si un étudiant est connecté, sa propre ligne. */
    public Classement classement(Integer etudiantId) {
        return JpaUtil.lire(em -> {
            UtilisateurDao dao = new UtilisateurDao(em);
            List<Utilisateur> top = dao.classement(10);
            List<LigneClassement> lignes = new java.util.ArrayList<>();
            for (Utilisateur u : top) {
                lignes.add(new LigneClassement(dao.rang(u.getPoints()), u.getId(), u.getNom(), u.getPoints(), u.getNbPresences()));
            }
            LigneClassement moi = null;
            if (etudiantId != null) {
                Utilisateur u = dao.parId(etudiantId);
                if (u != null && u.getRole() == fss.clubconnect.model.Role.ETUDIANT) {
                    moi = new LigneClassement(dao.rang(u.getPoints()), u.getId(), u.getNom(), u.getPoints(), u.getNbPresences());
                }
            }
            return new Classement(lignes, moi);
        });
    }

    public List<Notification> notifications(int etudiantId, long apresId) {
        return JpaUtil.lire(em -> new NotificationDao(em).depuis(etudiantId, apresId));
    }

    public long dernierIdNotification() {
        return JpaUtil.lire(em -> new NotificationDao(em).dernierId());
    }

    /** Appelé par l'écouteur JMS de Tomcat. */
    public void enregistrerNotification(int etudiantId, String type, String message) {
        JpaUtil.txVoid(em -> new NotificationDao(em).ajouter(
                new Notification(etudiantId, type, message.length() > 500 ? message.substring(0, 500) : message,
                        Horloge.maintenant())));
    }
}
