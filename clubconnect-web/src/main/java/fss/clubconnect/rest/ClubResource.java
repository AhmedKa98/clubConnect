package fss.clubconnect.rest;

import fss.clubconnect.metier.ClubMetier;
import fss.clubconnect.model.Club;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.util.List;

@Path("/clubs")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ClubResource {

    private final ClubMetier metier = new ClubMetier();

    @GET
    public List<Club> lister() { return metier.lister(); }

    @GET
    @Path("/{id}")
    public Club trouver(@PathParam("id") int id) { return metier.trouver(id); }

    @POST
    @RolesAllowed("OFFICER")
    public Response creer(Club c, @Context UriInfo uri) {
        Club cree = metier.creer(c);
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(cree.getId())).build()).entity(cree).build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("OFFICER")
    public Club modifier(@PathParam("id") int id, Club c) { return metier.modifier(id, c); }

    @DELETE
    @Path("/{id}")
    @RolesAllowed("OFFICER")
    public Response supprimer(@PathParam("id") int id) {
        metier.supprimer(id);
        return Response.noContent().build();
    }
}
