package fss.clubconnect.rest;

import fss.clubconnect.metier.SalleMetier;
import fss.clubconnect.model.Salle;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.util.List;

@Path("/salles")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SalleResource {

    private final SalleMetier metier = new SalleMetier();

    @GET
    public List<Salle> lister() { return metier.lister(); }

    @GET
    @Path("/{id}")
    public Salle trouver(@PathParam("id") int id) { return metier.trouver(id); }

    @POST
    @RolesAllowed("OFFICER")
    public Response creer(Salle s, @Context UriInfo uri) {
        Salle cree = metier.creer(s);
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(cree.getId())).build()).entity(cree).build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("OFFICER")
    public Salle modifier(@PathParam("id") int id, Salle s) { return metier.modifier(id, s); }

    /** 204 ; 409 si la salle est utilisée par un événement. */
    @DELETE
    @Path("/{id}")
    @RolesAllowed("OFFICER")
    public Response supprimer(@PathParam("id") int id) {
        metier.supprimer(id);
        return Response.noContent().build();
    }
}
