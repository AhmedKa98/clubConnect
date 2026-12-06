package fss.clubconnect.web;

import fss.clubconnect.Config;
import fss.clubconnect.dao.JpaUtil;
import fss.clubconnect.jms.NotificationListener;
import fss.clubconnect.jms.NotificationPublisher;
import fss.clubconnect.metier.Notifications;
import fss.clubconnect.rmi.RmiServeur;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Démarrage et arrêt propres de la partie répartie, dans la JVM de Tomcat :
 * base de données, registre RMI + ClubService, producteur et abonné JMS.
 */
@WebListener
public class DemarrageApplication implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(DemarrageApplication.class.getName());

    private RmiServeur rmi;
    private NotificationPublisher publisher;
    private NotificationListener ecouteur;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        JpaUtil.emf();
        LOG.info("Base de données connectée : " + Config.dbUrl().replaceAll("\\?.*", ""));
        if (Config.desactiverRepartition()) return;

        publisher = new NotificationPublisher();
        Notifications.utiliser(publisher);
        ecouteur = new NotificationListener();
        ecouteur.demarrer();

        rmi = new RmiServeur();
        try {
            rmi.demarrer();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "RMI non démarré : le scan de présence est indisponible", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (rmi != null) rmi.arreter();
        if (ecouteur != null) ecouteur.arreter();
        if (publisher != null) publisher.close();
        JpaUtil.fermer();
    }
}
