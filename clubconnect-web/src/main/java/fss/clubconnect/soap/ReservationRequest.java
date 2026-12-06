package fss.clubconnect.soap;

import fss.clubconnect.model.LocalDateTimeAdapter;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import java.time.LocalDateTime;

/** Demande de réservation envoyée par un système externe (converti XML <-> Java par JAXB). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "reservationRequest", propOrder = {"titre", "clubId", "salleId", "debut", "fin", "capacite"})
public class ReservationRequest {

    @XmlElement(required = true)
    private String titre;
    @XmlElement(required = true)
    private int clubId;
    @XmlElement(required = true)
    private int salleId;
    /** Format ISO : 2026-12-05T14:00:00 */
    @XmlElement(required = true)
    @XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
    private LocalDateTime debut;
    @XmlElement(required = true)
    @XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
    private LocalDateTime fin;
    /** Facultatif : capacité de la salle par défaut. */
    private Integer capacite;

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public int getClubId() { return clubId; }
    public void setClubId(int clubId) { this.clubId = clubId; }
    public int getSalleId() { return salleId; }
    public void setSalleId(int salleId) { this.salleId = salleId; }
    public LocalDateTime getDebut() { return debut; }
    public void setDebut(LocalDateTime debut) { this.debut = debut; }
    public LocalDateTime getFin() { return fin; }
    public void setFin(LocalDateTime fin) { this.fin = fin; }
    public Integer getCapacite() { return capacite; }
    public void setCapacite(Integer capacite) { this.capacite = capacite; }
}
