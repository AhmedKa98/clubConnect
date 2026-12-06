package fss.clubconnect.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Contrat RMI de ClubConnect : le scan de présence à l'entrée d'un événement.
 * <p>
 * L'objet est enregistré dans le registre RMI (port 1099) sous le nom JNDI
 * {@value #NOM_JNDI}. La borne de scan (autre JVM) et la ressource REST
 * /api/presences le retrouvent par un lookup JNDI.
 */
public interface ClubService extends Remote {

    /** Nom sous lequel l'objet distant est publié dans l'annuaire. */
    String NOM_JNDI = "ClubService";

    /**
     * Enregistre la présence de l'étudiant dont le QR code est scanné.
     *
     * @param jetonOfficer JWT de l'officer qui scanne (obtenu par POST /api/auth/login)
     * @param evenementId  événement concerné
     * @param qr           contenu du QR code affiché par l'étudiant
     * @return le résultat du scan (jamais null) ; les erreurs métier sont des statuts, pas des exceptions
     * @throws RemoteException erreur réseau ou erreur technique côté serveur
     */
    ResultatScan scannerPresence(String jetonOfficer, int evenementId, String qr) throws RemoteException;

    /** Vérifie que le serveur répond (utilisé par la borne au démarrage). */
    String ping() throws RemoteException;
}
