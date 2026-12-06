package fss.clubconnect.rest;

import com.fasterxml.jackson.core.JsonProcessingException;
import fss.clubconnect.metier.AccesRefuseException;
import fss.clubconnect.metier.AuthentificationException;
import fss.clubconnect.metier.ConflitException;
import fss.clubconnect.metier.ConflitSalleException;
import fss.clubconnect.metier.DonneeInvalideException;
import fss.clubconnect.metier.MetierException;
import fss.clubconnect.metier.RessourceIntrouvableException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.logging.Level;
import java.util.logging.Logger;

/** Traduit toute exception en code HTTP + corps JSON Erreur. La façade REST ne contient aucune règle. */
@Provider
public class ErreurMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(ErreurMapper.class.getName());

    @Context
    private HttpHeaders entetes;

    @Override
    public Response toResponse(Throwable e) {
        int statut;
        Erreur corps;
        if (e instanceof MetierException m) {
            statut = statutHttp(m);
            corps = new Erreur(m.getCode(), m.getMessage());
        } else if (e instanceof NotAuthorizedException
                || (e instanceof ForbiddenException && entetes.getHeaderString(HttpHeaders.AUTHORIZATION) == null)) {
            // @RolesAllowed répond 403 même sans jeton : sans en-tête Authorization, c'est un 401
            statut = 401;
            corps = new Erreur("NON_AUTHENTIFIE", "Connectez-vous (en-tête Authorization: Bearer <jeton>)");
        } else if (e instanceof ForbiddenException) {
            statut = 403;
            corps = new Erreur("ACCES_REFUSE", "Action réservée aux officers");
        } else if (e instanceof WebApplicationException w) {
            statut = w.getResponse().getStatus();
            corps = new Erreur(statut == 404 ? "INTROUVABLE" : "ERREUR_HTTP_" + statut, w.getMessage());
        } else if (e instanceof JsonProcessingException || e instanceof ProcessingException) {
            statut = 400;
            corps = new Erreur("JSON_INVALIDE", "Corps JSON illisible : " + e.getMessage().split("\n")[0]);
        } else {
            LOG.log(Level.SEVERE, "Erreur inattendue", e);
            statut = 500;
            corps = new Erreur("ERREUR_SERVEUR", "Erreur interne du serveur");
        }
        return Response.status(statut).entity(corps).type(MediaType.APPLICATION_JSON + ";charset=UTF-8").build();
    }

    static int statutHttp(MetierException m) {
        if (m instanceof DonneeInvalideException) return 400;
        if (m instanceof AuthentificationException) return 401;
        if (m instanceof AccesRefuseException) return 403;
        if (m instanceof RessourceIntrouvableException) return 404;
        if (m instanceof ConflitSalleException || m instanceof ConflitException) return 409;
        return 400;
    }
}
