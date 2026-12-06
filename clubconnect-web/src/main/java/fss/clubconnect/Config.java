package fss.clubconnect;

/**
 * Configuration lue dans les variables d'environnement (ou, à défaut, dans les
 * propriétés système -Dnom=valeur). Aucune adresse n'est codée en dur ailleurs.
 */
public final class Config {

    private Config() { }

    public static String get(String nom, String defaut) {
        String v = System.getenv(nom);
        if (v == null || v.isBlank()) {
            v = System.getProperty(nom);
        }
        return v == null || v.isBlank() ? defaut : v;
    }

    public static String dbUrl() {
        return get("DB_URL", "jdbc:mysql://localhost:3307/clubconnect?useSSL=false&allowPublicKeyRetrieval=true");
    }

    public static String dbUser() { return get("DB_USER", "clubconnect"); }

    public static String dbPass() { return get("DB_PASS", "clubconnect"); }

    /** "none" en production (db/schema.sql crée les tables), "create-drop" pour les tests. */
    public static String dbDdl() { return get("DB_DDL", "none"); }

    /** Secret des signatures JWT et QR. Valeur par défaut réservée au développement. */
    public static String appSecret() {
        return get("APP_SECRET", "dev-secret-a-changer-dans-le-fichier-.env-0123456789");
    }

    /** Adresse publique de l'application (affichée dans les liens et le README). */
    public static String publicUrl() { return get("PUBLIC_URL", "http://localhost:8080/clubconnect"); }

    /** Désactive RMI et JMS (tests unitaires). */
    public static boolean desactiverRepartition() {
        return Boolean.parseBoolean(get("CLUBCONNECT_SANS_REPARTITION", "false"));
    }
}
