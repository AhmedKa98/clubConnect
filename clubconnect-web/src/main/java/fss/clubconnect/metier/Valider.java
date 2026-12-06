package fss.clubconnect.metier;

final class Valider {

    private Valider() { }

    static String texte(String valeur, String champ, int min, int max) {
        if (valeur == null || valeur.isBlank()) {
            throw new DonneeInvalideException("Le champ « " + champ + " » est obligatoire");
        }
        String v = valeur.trim();
        if (v.length() < min || v.length() > max) {
            throw new DonneeInvalideException("Le champ « " + champ + " » doit faire de " + min + " à " + max + " caractères");
        }
        return v;
    }

    static void requis(Object valeur, String champ) {
        if (valeur == null) {
            throw new DonneeInvalideException("Le champ « " + champ + " » est obligatoire");
        }
    }
}
