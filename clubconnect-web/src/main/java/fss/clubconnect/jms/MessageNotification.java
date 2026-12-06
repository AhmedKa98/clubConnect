package fss.clubconnect.jms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.time.LocalDateTime;

/** Format du corps JSON d'un message du topic clubconnect.notifications. */
public record MessageNotification(String type, int etudiantId, String message, String date) {

    /** Propriétés JMS utilisées par les sélecteurs (ex. "etudiantId = 0 OR etudiantId = 42"). */
    public static final String PROP_TYPE = "type";
    public static final String PROP_ETUDIANT = "etudiantId";

    private static final ObjectMapper JSON = new ObjectMapper();

    public static MessageNotification nouveau(String type, int etudiantId, String message) {
        return new MessageNotification(type, etudiantId, message, LocalDateTime.now().withNano(0).toString());
    }

    public String versJson() {
        ObjectNode n = JSON.createObjectNode();
        n.put("type", type);
        n.put("etudiantId", etudiantId);
        n.put("message", message);
        n.put("date", date);
        return n.toString();
    }

    public static MessageNotification depuisJson(String json) throws IOException {
        JsonNode n = JSON.readTree(json);
        return new MessageNotification(n.path("type").asText(), n.path("etudiantId").asInt(),
                n.path("message").asText(), n.path("date").asText());
    }
}
