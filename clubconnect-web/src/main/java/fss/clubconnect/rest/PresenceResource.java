package fss.clubconnect.rest;

import fss.clubconnect.metier.DonneeInvalideException;
import fss.clubconnect.rmi.ClubService;
import fss.clubconnect.rmi.JndiRmi;
import fss.clubconnect.rmi.ResultatScan;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import javax.naming.NamingException;
import java.rmi.RemoteException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Scan depuis la caméra de la page web. La ressource fait le même lookup JNDI que la
 * borne Java et appelle l'objet distant ClubService : un seul chemin pour le scan.
 */
@Path("/presences")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PresenceResource {

    private static final Logger LOG = Logger.getLogger(PresenceResource.class.getName());

    public record Scan(Integer evenementId, String qr) { }

    @POST
    @RolesAllowed("OFFICER")
    public Response scanner(Scan scan, @Context HttpHeaders h) {
        if (scan == null || scan.evenementId() == null || scan.qr() == null || scan.qr().isBlank()) {
            throw new DonneeInvalideException("evenementId et qr sont obligatoires");
        }
        ResultatScan r;
        try {
            ClubService service = JndiRmi.clubService();
            r = service.scannerPresence(FiltreAuthentification.jeton(h), scan.evenementId(), scan.qr());
        } catch (NamingException | RemoteException e) {
            LOG.log(Level.SEVERE, "Appel RMI impossible", e);
            return Response.status(503).entity(new Erreur("RMI_INDISPONIBLE", "Service de scan RMI indisponible")).build();
        }
        int statut = switch (r.getStatut()) {
            case OK -> 201;
            case QR_INVALIDE -> 400;
            case NON_AUTORISE -> 403;
            case EVENEMENT_INTROUVABLE -> 404;
            case DEJA_PRESENT, HORS_CRENEAU -> 409;
        };
        return Response.status(statut).entity(r).build();
    }
}
