package fss.clubconnect.metier;

public class RessourceIntrouvableException extends MetierException {
    public RessourceIntrouvableException(String message) { super("INTROUVABLE", message); }
}
