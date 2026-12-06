package fss.clubconnect.rest;

import fss.clubconnect.metier.AuthMetier;
import fss.clubconnect.metier.JwtService;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.Map;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    public record Identifiants(String nom, String motDePasse) { }

    private final AuthMetier auth = new AuthMetier();

    /** 200 + jeton ; 400 si champ manquant ; 401 si identifiants faux. */
    @POST
    @Path("/login")
    public Map<String, Object> login(Identifiants id) {
        AuthMetier.Connexion c = auth.connecter(id == null ? null : id.nom(), id == null ? null : id.motDePasse());
        return Map.of("jeton", c.jeton(), "expireDansSecondes", JwtService.DUREE.toSeconds(), "utilisateur", c.utilisateur());
    }
}
