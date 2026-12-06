package fss.clubconnect.jms;

import fss.clubconnect.metier.Notifieur;

import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.DeliveryMode;
import javax.jms.JMSException;
import javax.jms.MessageProducer;
import javax.jms.Session;
import javax.jms.TextMessage;
import javax.jms.Topic;
import javax.naming.Context;
import javax.naming.NamingException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Producteur JMS : publie sur le topic (lookup JNDI de la fabrique et du topic).
 * La connexion est partagée (thread-safe) ; une Session est créée par envoi, car
 * une Session JMS ne doit servir qu'à un thread à la fois.
 * Si le broker est arrêté, l'envoi échoue proprement et l'appel métier continue.
 */
public class NotificationPublisher implements Notifieur, AutoCloseable {

    private static final Logger LOG = Logger.getLogger(NotificationPublisher.class.getName());

    private ConnectionFactory fabrique;
    private Topic topic;
    private Connection connexion;

    private synchronized Connection connexion() throws JMSException, NamingException {
        if (connexion == null) {
            if (fabrique == null) {
                Context ctx = JndiJms.contexte();
                try {
                    fabrique = (ConnectionFactory) ctx.lookup(JndiJms.FABRIQUE);
                    topic = (Topic) ctx.lookup(JndiJms.TOPIC);
                } finally {
                    ctx.close();
                }
            }
            Connection c = fabrique.createConnection();
            c.setExceptionListener(e -> {
                LOG.warning("Connexion JMS (producteur) perdue : " + e.getMessage());
                oublierConnexion();
            });
            c.start();
            connexion = c;
        }
        return connexion;
    }

    private synchronized void oublierConnexion() {
        if (connexion != null) {
            try {
                connexion.close();
            } catch (JMSException e) {
                LOG.log(Level.FINE, "Fermeture JMS", e);
            }
            connexion = null;
        }
    }

    @Override
    public void publier(String type, int etudiantId, String message) {
        MessageNotification m = MessageNotification.nouveau(type, etudiantId, message);
        Session session = null;
        try {
            // JMS 1.1 (ActiveMQ 5.15) : Session n'est pas AutoCloseable, on ferme dans finally
            session = connexion().createSession(false, Session.AUTO_ACKNOWLEDGE);
            MessageProducer producteur = session.createProducer(topic);
            producteur.setDeliveryMode(DeliveryMode.PERSISTENT);
            TextMessage tm = session.createTextMessage(m.versJson());
            tm.setStringProperty(MessageNotification.PROP_TYPE, type);
            tm.setIntProperty(MessageNotification.PROP_ETUDIANT, etudiantId);
            producteur.send(tm);
            LOG.info(() -> "JMS publié : " + type + " -> " + (etudiantId == 0 ? "tous" : "étudiant " + etudiantId));
        } catch (JMSException | NamingException e) {
            oublierConnexion();
            LOG.log(Level.WARNING, "ActiveMQ indisponible, notification " + type + " non envoyée : " + e.getMessage());
        } finally {
            if (session != null) {
                try {
                    session.close();
                } catch (JMSException e) {
                    LOG.log(Level.FINE, "Fermeture session JMS", e);
                }
            }
        }
    }

    @Override
    public void close() {
        oublierConnexion();
    }
}
