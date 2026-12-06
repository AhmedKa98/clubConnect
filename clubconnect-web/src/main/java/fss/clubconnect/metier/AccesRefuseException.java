package fss.clubconnect.metier;

/** Utilisateur connecté mais sans le droit nécessaire (ex. étudiant qui veut créer une salle). */
public class AccesRefuseException extends MetierException {
    public AccesRefuseException(String message) { super("ACCES_REFUSE", message); }
}
