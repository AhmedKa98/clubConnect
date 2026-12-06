package fss.clubconnect.rmi;

import java.io.Serial;
import java.io.Serializable;

/**
 * Réponse d'un scan. Elle traverse le réseau entre deux JVM : elle doit donc être
 * {@link Serializable}, sinon RMI lève une NotSerializableException.
 */
public class ResultatScan implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final StatutScan statut;
    private final String message;
    private final String etudiant;
    private final int pointsTotal;
    private final String nouveauBadge;

    public ResultatScan(StatutScan statut, String message, String etudiant, int pointsTotal, String nouveauBadge) {
        this.statut = statut;
        this.message = message;
        this.etudiant = etudiant;
        this.pointsTotal = pointsTotal;
        this.nouveauBadge = nouveauBadge;
    }

    public static ResultatScan erreur(StatutScan statut, String message) {
        return new ResultatScan(statut, message, null, 0, null);
    }

    public StatutScan getStatut() { return statut; }
    public String getMessage() { return message; }
    /** Nom de l'étudiant scanné (null en cas d'erreur). */
    public String getEtudiant() { return etudiant; }
    /** Total de points de l'étudiant après le scan. */
    public int getPointsTotal() { return pointsTotal; }
    /** Badge gagné par ce scan, ou null. */
    public String getNouveauBadge() { return nouveauBadge; }

    @Override
    public String toString() {
        return statut + " - " + message
                + (etudiant != null ? " [" + etudiant + ", " + pointsTotal + " pts" : "")
                + (nouveauBadge != null ? ", badge " + nouveauBadge : "")
                + (etudiant != null ? "]" : "");
    }
}
