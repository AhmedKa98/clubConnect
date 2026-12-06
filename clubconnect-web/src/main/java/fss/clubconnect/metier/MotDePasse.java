package fss.clubconnect.metier;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Hachage des mots de passe avec sel : PBKDF2-HMAC-SHA256.
 * Format stocké : pbkdf2$iterations$sel(base64)$hache(base64).
 * Deux mots de passe identiques donnent deux hachés différents grâce au sel aléatoire.
 */
public final class MotDePasse {

    private static final int ITERATIONS = 120_000;
    private static final int TAILLE_SEL = 16;
    private static final int TAILLE_HACHE_BITS = 256;
    private static final SecureRandom ALEA = new SecureRandom();

    private MotDePasse() { }

    public static String hacher(String motDePasse) {
        byte[] sel = new byte[TAILLE_SEL];
        ALEA.nextBytes(sel);
        byte[] hache = pbkdf2(motDePasse.toCharArray(), sel, ITERATIONS);
        Base64.Encoder b64 = Base64.getEncoder();
        return "pbkdf2$" + ITERATIONS + "$" + b64.encodeToString(sel) + "$" + b64.encodeToString(hache);
    }

    public static boolean verifier(String motDePasse, String stocke) {
        if (motDePasse == null || stocke == null) return false;
        String[] parties = stocke.split("\\$");
        if (parties.length != 4 || !"pbkdf2".equals(parties[0])) return false;
        int iterations = Integer.parseInt(parties[1]);
        byte[] sel = Base64.getDecoder().decode(parties[2]);
        byte[] attendu = Base64.getDecoder().decode(parties[3]);
        byte[] calcule = pbkdf2(motDePasse.toCharArray(), sel, iterations);
        // comparaison en temps constant
        return MessageDigest.isEqual(attendu, calcule);
    }

    private static byte[] pbkdf2(char[] mdp, byte[] sel, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(mdp, sel, iterations, TAILLE_HACHE_BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 indisponible", e);
        }
    }

    /** Outil : java ... MotDePasse motdepasse  => affiche un haché à coller dans schema.sql. */
    public static void main(String[] args) {
        for (String a : args) {
            System.out.println(a + " -> " + hacher(a));
        }
    }
}
