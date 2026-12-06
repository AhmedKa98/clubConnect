package fss.clubconnect.rmi;

import fss.clubconnect.metier.PresenceMetier;

import java.io.Serial;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Objet distant (côté serveur). Le skeleton est généré dynamiquement par le runtime RMI.
 * Chaque appel distant est servi dans un thread RMI distinct : cette classe ne garde
 * aucun état modifiable et délègue au métier, qui protège ses sections critiques.
 * Façade mince : aucune règle ici, seulement la conversion des erreurs.
 */
public class ClubServiceImpl extends UnicastRemoteObject implements ClubService {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(ClubServiceImpl.class.getName());

    private final transient PresenceMetier presences = new PresenceMetier();

    /** @param port port fixe d'export (1100), pour pouvoir l'ouvrir dans un pare-feu */
    public ClubServiceImpl(int port) throws RemoteException {
        super(port);
    }

    @Override
    public ResultatScan scannerPresence(String jetonOfficer, int evenementId, String qr) throws RemoteException {
        try {
            ResultatScan r = presences.scanner(jetonOfficer, evenementId, qr);
            LOG.info(() -> "RMI scannerPresence(evt " + evenementId + ") -> " + r.getStatut()
                    + " [thread " + Thread.currentThread().getName() + "]");
            return r;
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Erreur technique pendant le scan", e);
            throw new RemoteException("Erreur serveur pendant le scan : " + e.getMessage(), e);
        }
    }

    @Override
    public String ping() {
        return "ClubConnect RMI OK";
    }
}
