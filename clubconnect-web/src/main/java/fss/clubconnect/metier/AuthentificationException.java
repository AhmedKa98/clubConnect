package fss.clubconnect.metier;

/** Identifiants faux, jeton absent ou expiré. */
public class AuthentificationException extends MetierException {
    public AuthentificationException(String message) { super("NON_AUTHENTIFIE", message); }
}
