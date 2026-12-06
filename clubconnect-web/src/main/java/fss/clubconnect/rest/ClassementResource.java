package fss.clubconnect.rest;

import fss.clubconnect.metier.ProfilMetier;
import fss.clubconnect.metier.UtilisateurConnecte;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;

/** Top 10 public ; si un étudiant est connecté, sa ligne est ajoutée dans « moi ». */
@Path("/classement")
@Produces(MediaType.APPLICATION_JSON)
public class ClassementResource {

    private final ProfilMetier profil = new ProfilMetier();

    @GET
    public ProfilMetier.Classement classement(@Context SecurityContext sc) {
        UtilisateurConnecte u = FiltreAuthentification.utilisateur(sc);
        return profil.classement(u == null ? null : u.id());
    }
}
