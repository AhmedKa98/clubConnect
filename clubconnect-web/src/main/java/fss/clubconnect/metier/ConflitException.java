package fss.clubconnect.metier;

/** Violation d'une contrainte de cohérence (nom déjà pris, salle utilisée...). */
public class ConflitException extends MetierException {
    public ConflitException(String code, String message) { super(code, message); }
}
