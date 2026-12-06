package fss.clubconnect.metier;

/** La salle est déjà occupée sur ce créneau. */
public class ConflitSalleException extends MetierException {
    public ConflitSalleException(String message) { super("CONFLIT_SALLE", message); }
}
