package fss.clubconnect.metier;

import fss.clubconnect.model.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class SecuriteTest {

    @AfterEach
    void horlogeNormale() {
        QrService.horlogePourTests(Clock.systemUTC());
    }

    @Test
    void motDePasseSaleEtVerifiable() {
        String h1 = MotDePasse.hacher("secret123");
        String h2 = MotDePasse.hacher("secret123");
        assertNotEquals(h1, h2, "le sel rend deux hachés du même mot de passe différents");
        assertTrue(MotDePasse.verifier("secret123", h1));
        assertTrue(MotDePasse.verifier("secret123", h2));
        assertFalse(MotDePasse.verifier("Secret123", h1));
        assertFalse(h1.contains("secret123"));
    }

    @Test
    void jwtValideEtFalsifie() {
        String jeton = JwtService.creer(5, "omar", Role.ETUDIANT);
        UtilisateurConnecte u = JwtService.verifier(jeton);
        assertEquals(5, u.id());
        assertEquals(Role.ETUDIANT, u.role());

        // un étudiant qui modifie son rôle dans la charge utile casse la signature
        String[] p = jeton.split("\\.");
        String faux = p[0] + "." + p[1].substring(0, p[1].length() - 2) + "xx." + p[2];
        assertThrows(AuthentificationException.class, () -> JwtService.verifier(faux));
        assertThrows(AuthentificationException.class, () -> JwtService.verifier(""));
    }

    @Test
    void qrValideAuPlus60Secondes() {
        Instant t0 = Instant.parse("2026-12-05T10:00:00Z");
        QrService.horlogePourTests(Clock.fixed(t0, ZoneOffset.UTC));
        String qr = QrService.generer(42);
        assertEquals(42, QrService.verifier(qr));

        QrService.horlogePourTests(Clock.fixed(t0.plusSeconds(45), ZoneOffset.UTC));
        assertEquals(42, QrService.verifier(qr), "fenêtre précédente encore acceptée");

        QrService.horlogePourTests(Clock.fixed(t0.plusSeconds(61), ZoneOffset.UTC));
        assertThrows(DonneeInvalideException.class, () -> QrService.verifier(qr), "capture d'écran périmée refusée");
    }

    @Test
    void qrFalsifieRefuse() {
        String qr = QrService.generer(42);
        String autreEtudiant = "43" + qr.substring(2);
        assertThrows(DonneeInvalideException.class, () -> QrService.verifier(autreEtudiant));
        assertThrows(DonneeInvalideException.class, () -> QrService.verifier("n'importe quoi"));
    }
}
