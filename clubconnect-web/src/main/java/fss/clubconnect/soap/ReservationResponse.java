package fss.clubconnect.soap;

import fss.clubconnect.model.Evenement;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Réponse de reserverSalle : l'événement créé (objet métier converti en XML par JAXB). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "reservationResponse", propOrder = {"message", "evenement"})
public class ReservationResponse {

    private String message;
    private Evenement evenement;

    public ReservationResponse() { }

    public ReservationResponse(String message, Evenement evenement) {
        this.message = message;
        this.evenement = evenement;
    }

    public String getMessage() { return message; }
    public Evenement getEvenement() { return evenement; }
}
