package fss.clubconnect.rmi;

/** Issue possible d'un scan de présence. */
public enum StatutScan {
    /** Présence enregistrée, points attribués. */
    OK,
    /** L'étudiant est déjà compté pour cet événement. */
    DEJA_PRESENT,
    /** QR expiré (plus de 60 s), mal formé ou signature fausse. */
    QR_INVALIDE,
    /** Jeton absent, expiré, ou l'utilisateur n'est pas officer. */
    NON_AUTORISE,
    /** Aucun événement avec cet identifiant. */
    EVENEMENT_INTROUVABLE,
    /** Scan en dehors de la fenêtre [début - 30 min, fin]. */
    HORS_CRENEAU
}
