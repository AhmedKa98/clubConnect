package fss.clubconnect.metier;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Point d'accès du métier à la messagerie. Une panne d'ActiveMQ ne doit jamais
 * faire échouer une opération métier : l'erreur est journalisée et on continue.
 */
public final class Notifications {

    private static final Logger LOG = Logger.getLogger(Notifications.class.getName());
    private static volatile Notifieur notifieur =
            (type, id, msg) -> LOG.fine(() -> "Notification non envoyée (JMS non démarré) : " + type + " " + msg);

    private Notifications() { }

    public static void utiliser(Notifieur n) { notifieur = n; }

    public static void publier(String type, int etudiantId, String message) {
        try {
            notifieur.publier(type, etudiantId, message);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Notification " + type + " perdue : " + e.getMessage(), e);
        }
    }
}
