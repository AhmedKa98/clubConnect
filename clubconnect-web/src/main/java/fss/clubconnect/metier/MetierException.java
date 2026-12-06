package fss.clubconnect.metier;

/**
 * Racine des erreurs métier. Chaque façade la traduit dans sa technologie :
 * code HTTP (REST), SOAP Fault (SOAP) ou statut de ResultatScan (RMI).
 */
public class MetierException extends RuntimeException {

    private final String code;

    public MetierException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() { return code; }
}
