package fss.clubconnect.rest;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.filter.RolesAllowedDynamicFeature;

/** Point d'entrée JAX-RS : toutes les ressources sous /api. */
@ApplicationPath("/api")
public class ApiApplication extends ResourceConfig {
    public ApiApplication() {
        packages("fss.clubconnect.rest");
        register(JacksonFeature.withoutExceptionMappers());
        register(RolesAllowedDynamicFeature.class); // active @RolesAllowed
    }
}
