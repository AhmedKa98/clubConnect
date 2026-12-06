package fss.clubconnect.rest;

import java.time.LocalDateTime;

/** Format unique des erreurs REST : {"code": "...", "message": "...", "horodatage": "..."}. */
public record Erreur(String code, String message, String horodatage) {
    public Erreur(String code, String message) {
        this(code, message, LocalDateTime.now().withNano(0).toString());
    }
}
