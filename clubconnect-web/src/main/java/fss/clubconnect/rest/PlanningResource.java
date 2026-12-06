package fss.clubconnect.rest;

import fss.clubconnect.xml.PlanningXml;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/** Le planning des salles en XML, conforme à xml/planning.xsd, construit depuis la base. */
@Path("/planning.xml")
public class PlanningResource {

    @GET
    @Produces(MediaType.APPLICATION_XML + ";charset=UTF-8")
    public String planning() {
        return PlanningXml.depuisBase();
    }
}
