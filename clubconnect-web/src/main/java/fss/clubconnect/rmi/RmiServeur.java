package fss.clubconnect.rmi;

import fss.clubconnect.Config;

import javax.naming.Context;
import javax.naming.NamingException;
import java.rmi.NoSuchObjectException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Démarre le registre RMI (1099) dans la JVM de Tomcat et y publie ClubService par JNDI.
 * Appelé depuis le ServletContextListener : le chargeur de classes de la webapp est alors
 * le chargeur courant du thread, ce qui permet au registre de charger l'interface ClubService.
 */
public class RmiServeur {

    private static final Logger LOG = Logger.getLogger(RmiServeur.class.getName());

    private Registry registre;
    private ClubServiceImpl service;

    public void demarrer() throws RemoteException, NamingException {
        int portRegistre = Integer.parseInt(Config.get("RMI_PORT", "1099"));
        int portObjet = Integer.parseInt(Config.get("RMI_OBJET_PORT", "1100"));
        try {
            registre = LocateRegistry.createRegistry(portRegistre);
        } catch (RemoteException e) {
            // registre déjà lancé (rechargement de la webapp, ou rmiregistry externe)
            LOG.warning("Registre RMI déjà présent sur le port " + portRegistre + " : on le réutilise");
            registre = null;
        }
        service = new ClubServiceImpl(portObjet);
        Context ctx = JndiRmi.contexte();
        try {
            ctx.rebind(ClubService.NOM_JNDI, service);
        } finally {
            ctx.close();
        }
        LOG.info("RMI : ClubService publié (registre " + portRegistre + ", objet " + portObjet + ")");
    }

    public void arreter() {
        try {
            Context ctx = JndiRmi.contexte();
            try {
                ctx.unbind(ClubService.NOM_JNDI);
            } finally {
                ctx.close();
            }
        } catch (NamingException e) {
            LOG.log(Level.FINE, "unbind RMI", e);
        }
        try {
            if (service != null) UnicastRemoteObject.unexportObject(service, true);
            if (registre != null) UnicastRemoteObject.unexportObject(registre, true);
        } catch (NoSuchObjectException e) {
            LOG.log(Level.FINE, "unexport RMI", e);
        }
        LOG.info("RMI : registre arrêté, ports libérés");
    }
}
