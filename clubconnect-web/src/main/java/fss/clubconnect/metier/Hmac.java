package fss.clubconnect.metier;

import fss.clubconnect.Config;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

/** Signature HMAC-SHA256 partagée par le JWT et le QR code. */
final class Hmac {

    private Hmac() { }

    static String signer(String donnees, String usage) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            // une clé dérivée par usage : un QR ne peut pas servir de JWT et inversement
            byte[] cle = (Config.appSecret() + ":" + usage).getBytes(StandardCharsets.UTF_8);
            mac.init(new SecretKeySpec(cle, "HmacSHA256"));
            byte[] sig = mac.doFinal(donnees.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(sig);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 indisponible", e);
        }
    }

    static boolean egal(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
