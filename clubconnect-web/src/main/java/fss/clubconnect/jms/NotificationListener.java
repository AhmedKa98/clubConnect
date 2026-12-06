package fss.clubconnect.jms;

import fss.clubconnect.metier.ProfilMetier;

import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.MessageListener;
import javax.jms.Session;
import javax.jms.TextMessage;
import javax.jms.Topic;
import javax.jms.TopicSubscriber;
import javax.naming.Context;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Abonné durable du topic, dans Tomcat (clientID clubconnect-web).
 * Chaque message reçu est rangé dans la table notification ; la page web la lit toutes les 3 s.
 * Un thread de surveillance se reconnecte toutes les 10 s si le broker est arrêté.
 * onMessage() est appelé dans un thread du client ActiveMQ, pas dans un thread de Tomcat.
 */
public class NotificationListener implements MessageListener, Runnable {

    private static final Logger LOG = Logger.getLogger(NotificationListener.class.getName());
    public static final String CLIENT_ID = "clubconnect-web";
    public static final String ABONNEMENT = "web-notifications";

    private final ProfilMetier profil = new ProfilMetier();
    private final Object signal = new Object();
    private volatile boolean actif = true;
    private volatile boolean connecte = false;
    private Connection connexion;
    private Thread thread;

    public void demarrer() {
        thread = new Thread(this, "jms-ecouteur");
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public void run() {
        while (actif) {
            if (!connecte) {
                try {
                    connecter();
                    LOG.info("Abonné durable JMS connecté (" + CLIENT_ID + "/" + ABONNEMENT + ")");
                } catch (Exception e) {
                    LOG.warning("ActiveMQ injoignable, nouvel essai dans 10 s : " + e.getMessage());
                    fermer();
                }
            }
            synchronized (signal) {
                try {
                    signal.wait(10_000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private void connecter() throws Exception {
        Context ctx = JndiJms.contexte();
        ConnectionFactory fabrique;
        Topic topic;
        try {
            fabrique = (ConnectionFactory) ctx.lookup(JndiJms.FABRIQUE);
            topic = (Topic) ctx.lookup(JndiJms.TOPIC);
        } finally {
            ctx.close();
        }
        connexion = fabrique.createConnection();
        connexion.setClientID(CLIENT_ID);
        connexion.setExceptionListener(e -> {
            LOG.warning("Connexion JMS (écouteur) perdue : " + e.getMessage());
            fermer();
            synchronized (signal) {
                signal.notifyAll();
            }
        });
        Session session = connexion.createSession(false, Session.AUTO_ACKNOWLEDGE);
        TopicSubscriber abonne = session.createDurableSubscriber(topic, ABONNEMENT);
        abonne.setMessageListener(this);
        connexion.start();
        connecte = true;
    }

    @Override
    public void onMessage(Message message) {
        try {
            if (message instanceof TextMessage tm) {
                MessageNotification m = MessageNotification.depuisJson(tm.getText());
                profil.enregistrerNotification(m.etudiantId(), m.type(), m.message());
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Message JMS ignoré : " + e.getMessage(), e);
        }
    }

    private synchronized void fermer() {
        connecte = false;
        if (connexion != null) {
            try {
                connexion.close();
            } catch (JMSException e) {
                LOG.log(Level.FINE, "Fermeture JMS", e);
            }
            connexion = null;
        }
    }

    public void arreter() {
        actif = false;
        fermer();
        synchronized (signal) {
            signal.notifyAll();
        }
    }
}
