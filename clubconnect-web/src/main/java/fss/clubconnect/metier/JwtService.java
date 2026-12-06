package fss.clubconnect.metier;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import fss.clubconnect.model.Role;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/** JWT (en-tête.charge.signature) signé HMAC-SHA256, valable 8 h. */
public final class JwtService {

    public static final Duration DUREE = Duration.ofHours(8);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final String ENTETE = B64.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private JwtService() { }

    public static String creer(int id, String nom, Role role) {
        ObjectNode charge = JSON.createObjectNode();
        charge.put("sub", id);
        charge.put("nom", nom);
        charge.put("role", role.name());
        charge.put("exp", Instant.now().plus(DUREE).getEpochSecond());
        String corps = B64.encodeToString(charge.toString().getBytes(StandardCharsets.UTF_8));
        String aSigner = ENTETE + "." + corps;
        return aSigner + "." + Hmac.signer(aSigner, "jwt");
    }

    /** @throws AuthentificationException si le jeton est absent, falsifié ou expiré */
    public static UtilisateurConnecte verifier(String jeton) {
        if (jeton == null || jeton.isBlank()) {
            throw new AuthentificationException("Jeton absent");
        }
        String[] p = jeton.trim().split("\\.");
        if (p.length != 3 || !Hmac.egal(Hmac.signer(p[0] + "." + p[1], "jwt"), p[2])) {
            throw new AuthentificationException("Jeton invalide");
        }
        try {
            JsonNode charge = JSON.readTree(Base64.getUrlDecoder().decode(p[1]));
            if (charge.get("exp").asLong() < Instant.now().getEpochSecond()) {
                throw new AuthentificationException("Jeton expiré, reconnectez-vous");
            }
            return new UtilisateurConnecte(charge.get("sub").asInt(), charge.get("nom").asText(),
                    Role.valueOf(charge.get("role").asText()));
        } catch (java.io.IOException | IllegalArgumentException | NullPointerException e) {
            throw new AuthentificationException("Jeton illisible");
        }
    }
}
