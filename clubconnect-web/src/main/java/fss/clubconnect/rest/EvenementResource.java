package fss.clubconnect.rest;

import fss.clubconnect.metier.DonneeInvalideException;
import fss.clubconnect.metier.EvenementMetier;
import fss.clubconnect.metier.EvenementSaisie;
import fss.clubconnect.model.Evenement;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@Path("/evenements")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EvenementResource {

    private final EvenementMetier metier = new EvenementMetier();

    /** Filtres facultatifs : ?clubId=1&date=2026-12-05. Liste vide = 200 []. */
    @GET
    public List<Evenement> lister(@QueryParam("clubId") Integer clubId, @QueryParam("date") String date) {
        LocalDate jour = null;
        if (date != null && !date.isBlank()) {
            try {
                jour = LocalDate.parse(date);
            } catch (DateTimeParseException e) {
                throw new DonneeInvalideException("date attendue au format AAAA-MM-JJ");
            }
        }
        return metier.lister(clubId, jour);
    }

    @GET
    @Path("/{id}")
    public Evenement trouver(@PathParam("id") int id) { return metier.trouver(id); }

    /** 201 ; 409 CONFLIT_SALLE si la salle est occupée. */
    @POST
    @RolesAllowed("OFFICER")
    public Response creer(EvenementSaisie s, @Context UriInfo uri) {
        Evenement cree = metier.creer(s);
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(cree.getId())).build()).entity(cree).build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("OFFICER")
    public Evenement modifier(@PathParam("id") int id, EvenementSaisie s) { return metier.modifier(id, s); }

    /** Annulation : les étudiants déjà scannés sont notifiés par JMS. */
    @DELETE
    @Path("/{id}")
    @RolesAllowed("OFFICER")
    public Response supprimer(@PathParam("id") int id) {
        metier.supprimer(id);
        return Response.noContent().build();
    }
}
