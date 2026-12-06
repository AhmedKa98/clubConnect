package fss.clubconnect.metier;

import fss.clubconnect.model.Role;

import java.security.Principal;

/** Identité extraite d'un JWT valide. */
public record UtilisateurConnecte(int id, String nom, Role role) implements Principal {

    @Override
    public String getName() { return nom; }

    public boolean estOfficer() { return role == Role.OFFICER; }
}
