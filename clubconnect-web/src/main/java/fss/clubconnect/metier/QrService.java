package fss.clubconnect.metier;

import java.time.Clock;

/**
 * QR code rotatif : contenu = idEtudiant.fenetre.signature, où fenetre = secondes / 30.
 * Le serveur accepte la fenêtre courante et la précédente : un QR vit au plus 60 s,
 * donc une capture d'écran ancienne est refusée.
 */
public final class QrService {

    public static final int FENETRE_SECONDES = 30;
    private static Clock horloge = Clock.systemUTC();

    private QrService() { }

    static void horlogePourTests(Clock c) { horloge = c; }

    private static long fenetreCourante() {
        return horloge.millis() / 1000 / FENETRE_SECONDES;
    }

    public static String generer(int etudiantId) {
        String donnees = etudiantId + "." + fenetreCourante();
        return donnees + "." + Hmac.signer(donnees, "qr");
    }

    /** Secondes restantes avant le prochain QR. */
    public static int secondesRestantes() {
        long s = horloge.millis() / 1000;
        return (int) (FENETRE_SECONDES - s % FENETRE_SECONDES);
    }

    /**
     * @return l'id de l'étudiant si le QR est authentique et récent
     * @throws DonneeInvalideException sinon (QR_INVALIDE côté RMI)
     */
    public static int verifier(String qr) {
        if (qr == null) throw new DonneeInvalideException("QR vide");
        String[] p = qr.trim().split("\\.");
        if (p.length != 3) throw new DonneeInvalideException("QR mal formé");
        if (!Hmac.egal(Hmac.signer(p[0] + "." + p[1], "qr"), p[2])) {
            throw new DonneeInvalideException("Signature du QR incorrecte");
        }
        long fenetre;
        int id;
        try {
            fenetre = Long.parseLong(p[1]);
            id = Integer.parseInt(p[0]);
        } catch (NumberFormatException e) {
            throw new DonneeInvalideException("QR mal formé");
        }
        long age = fenetreCourante() - fenetre;
        if (age < 0 || age > 1) {
            throw new DonneeInvalideException("QR expiré : demandez à l'étudiant d'afficher son QR actuel");
        }
        return id;
    }
}
