package fss.clubconnect.metier;

import fss.clubconnect.dao.EvenementDao;
import fss.clubconnect.dao.JpaUtil;
import fss.clubconnect.dao.PresenceDao;
import fss.clubconnect.dao.UtilisateurDao;
import fss.clubconnect.model.BadgeObtenu;
import fss.clubconnect.model.Evenement;
import fss.clubconnect.model.Presence;
import fss.clubconnect.model.Role;
import fss.clubconnect.model.Utilisateur;
import fss.clubconnect.rmi.ResultatScan;
import fss.clubconnect.rmi.StatutScan;
import jakarta.persistence.PersistenceException;

import java.time.LocalDateTime;

/** Scan de présence : appelé par la façade RMI (borne et REST passent tous deux par RMI). */
public class PresenceMetier {

    public static final int POINTS_PAR_PRESENCE = 10;
    public static final int MINUTES_AVANT_DEBUT = 30;
    private static final Object VERROU_SCAN = new Object();

    public ResultatScan scanner(String jetonOfficer, int evenementId, String qr) {
        UtilisateurConnecte officer;
        try {
            officer = JwtService.verifier(jetonOfficer);
        } catch (AuthentificationException e) {
            return ResultatScan.erreur(StatutScan.NON_AUTORISE, e.getMessage());
        }
        if (!officer.estOfficer()) {
            return ResultatScan.erreur(StatutScan.NON_AUTORISE, "Seul un officer peut scanner");
        }
        int etudiantId;
        try {
            etudiantId = QrService.verifier(qr);
        } catch (DonneeInvalideException e) {
            return ResultatScan.erreur(StatutScan.QR_INVALIDE, e.getMessage());
        }

        ResultatScan r;
        try {
            synchronized (VERROU_SCAN) {
                r = JpaUtil.tx(em -> enregistrer(em, officer, evenementId, etudiantId));
            }
        } catch (PersistenceException e) {
            // contrainte unique (evenement_id, etudiant_id) : un autre processus a scanné en même temps
            return ResultatScan.erreur(StatutScan.DEJA_PRESENT, "Présence déjà enregistrée");
        }
        if (r.getStatut() == StatutScan.OK) {
            Notifications.publier(Notifieur.POINTS, etudiantId,
                    "+" + POINTS_PAR_PRESENCE + " points ! Vous avez maintenant " + r.getPointsTotal() + " points.");
            if (r.getNouveauBadge() != null) {
                Notifications.publier(Notifieur.BADGE, etudiantId, "Nouveau badge débloqué : " + r.getNouveauBadge());
            }
        }
        return r;
    }

    private ResultatScan enregistrer(jakarta.persistence.EntityManager em, UtilisateurConnecte officer,
                                     int evenementId, int etudiantId) {
        Evenement evt = new EvenementDao(em).parId(evenementId);
        if (evt == null) {
            return ResultatScan.erreur(StatutScan.EVENEMENT_INTROUVABLE, "Événement " + evenementId + " introuvable");
        }
        LocalDateTime maintenant = Horloge.maintenant();
        if (maintenant.isBefore(evt.getDebut().minusMinutes(MINUTES_AVANT_DEBUT)) || maintenant.isAfter(evt.getFin())) {
            return ResultatScan.erreur(StatutScan.HORS_CRENEAU,
                    "Le scan est ouvert de 30 min avant le début jusqu'à la fin de l'événement");
        }
        UtilisateurDao users = new UtilisateurDao(em);
        Utilisateur etu = users.parId(etudiantId);
        if (etu == null || etu.getRole() != Role.ETUDIANT) {
            return ResultatScan.erreur(StatutScan.QR_INVALIDE, "Étudiant inconnu");
        }
        PresenceDao presences = new PresenceDao(em);
        if (presences.existe(evenementId, etudiantId)) {
            return new ResultatScan(StatutScan.DEJA_PRESENT, etu.getNom() + " est déjà compté pour cet événement",
                    etu.getNom(), etu.getPoints(), null);
        }
        presences.ajouter(new Presence(evenementId, etudiantId, officer.id(), maintenant));
        em.flush();
        users.ajouterPresence(etudiantId, POINTS_PAR_PRESENCE);
        em.refresh(etu);

        String badge = null;
        if (etu.getNbPresences() == 1) badge = BadgeObtenu.NOUVEAU;
        else if (etu.getNbPresences() == 5) badge = BadgeObtenu.REGULIER;
        if (badge != null) users.ajouterBadge(new BadgeObtenu(etudiantId, badge, maintenant));

        return new ResultatScan(StatutScan.OK, "Présence enregistrée pour « " + evt.getTitre() + " »",
                etu.getNom(), etu.getPoints(), badge);
    }
}
