package fss.clubconnect.rest;

import fss.clubconnect.metier.AuthentificationException;
import fss.clubconnect.metier.JwtService;
import fss.clubconnect.metier.UtilisateurConnecte;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;

import java.security.Principal;

/**
 * Lit « Authorization: Bearer &lt;JWT&gt; » et installe l'utilisateur dans le SecurityContext.
 * Les droits sont ensuite vérifiés par @RolesAllowed (401 sans jeton, 403 si mauvais rôle).
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class FiltreAuthentification implements ContainerRequestFilter {

    @Override
    public void filter(ContainerRequestContext req) {
        String entete = req.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (entete == null || !entete.startsWith("Bearer ")) {
            return; // visiteur : seules les ressources publiques répondront
        }
        UtilisateurConnecte u;
        try {
            u = JwtService.verifier(entete.substring(7));
        } catch (AuthentificationException e) {
            req.abortWith(Response.status(401).type(MediaType.APPLICATION_JSON + ";charset=UTF-8")
                    .entity(new Erreur(e.getCode(), e.getMessage())).build());
            return;
        }
        boolean https = req.getSecurityContext().isSecure();
        req.setSecurityContext(new SecurityContext() {
            @Override public Principal getUserPrincipal() { return u; }
            @Override public boolean isUserInRole(String role) { return u.role().name().equals(role); }
            @Override public boolean isSecure() { return https; }
            @Override public String getAuthenticationScheme() { return "Bearer"; }
        });
    }

    /** Utilisateur connecté ou null. */
    static UtilisateurConnecte utilisateur(SecurityContext sc) {
        return sc.getUserPrincipal() instanceof UtilisateurConnecte u ? u : null;
    }

    static String jeton(HttpHeaders h) {
        String entete = h.getHeaderString(HttpHeaders.AUTHORIZATION);
        return entete != null && entete.startsWith("Bearer ") ? entete.substring(7) : null;
    }
}
