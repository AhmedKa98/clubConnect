package fss.clubconnect.metier;

public class DonneeInvalideException extends MetierException {
    public DonneeInvalideException(String message) { super("DONNEE_INVALIDE", message); }
}
