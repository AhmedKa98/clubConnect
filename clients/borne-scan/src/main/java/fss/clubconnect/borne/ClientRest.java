package fss.clubconnect.borne;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Petit client HTTP pour deux appels REST : la connexion de l'officer (pour obtenir son JWT)
 * et la liste des événements. Le scan, lui, passe par RMI.
 */
public class ClientRest {

    public record Evenement(int id, String titre) {
        @Override public String toString() { return "#" + id + "  " + titre; }
    }

    private static final Pattern JETON = Pattern.compile("\"jeton\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern MESSAGE = Pattern.compile("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern EVENEMENT = Pattern.compile("\\{\"id\"\\s*:\\s*(\\d+)\\s*,\\s*\"titre\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String base;

    public ClientRest(String base) {
        this.base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    public String connecter(String nom, String motDePasse) throws IOException, InterruptedException {
        String corps = "{\"nom\":\"" + json(nom) + "\",\"motDePasse\":\"" + json(motDePasse) + "\"}";
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + "/auth/login"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(corps)).build();
        HttpResponse<String> rep = http.send(req, HttpResponse.BodyHandlers.ofString());
        Matcher m = JETON.matcher(rep.body());
        if (rep.statusCode() != 200 || !m.find()) {
            Matcher msg = MESSAGE.matcher(rep.body());
            throw new IOException(msg.find() ? msg.group(1) : "Connexion refusée (HTTP " + rep.statusCode() + ")");
        }
        return m.group(1);
    }

    public List<Evenement> evenements() throws IOException, InterruptedException {
        HttpResponse<String> rep = http.send(HttpRequest.newBuilder(URI.create(base + "/evenements")).build(),
                HttpResponse.BodyHandlers.ofString());
        List<Evenement> liste = new ArrayList<>();
        Matcher m = EVENEMENT.matcher(rep.body());
        while (m.find()) liste.add(new Evenement(Integer.parseInt(m.group(1)), m.group(2).replace("\\\"", "\"")));
        return liste;
    }

    private static String json(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
