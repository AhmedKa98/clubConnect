package fss.clubconnect.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Présence d'un étudiant à un événement : unique par (événement, étudiant). */
@Entity
@Table(name = "presence",
        uniqueConstraints = @UniqueConstraint(name = "uk_presence", columnNames = {"evenement_id", "etudiant_id"}))
public class Presence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "evenement_id", nullable = false)
    private int evenementId;

    @Column(name = "etudiant_id", nullable = false)
    private int etudiantId;

    @Column(name = "officer_id", nullable = false)
    private int officerId;

    @Column(name = "scanne_le", nullable = false)
    private LocalDateTime scanneLe;

    public Presence() { }

    public Presence(int evenementId, int etudiantId, int officerId, LocalDateTime scanneLe) {
        this.evenementId = evenementId;
        this.etudiantId = etudiantId;
        this.officerId = officerId;
        this.scanneLe = scanneLe;
    }

    public Integer getId() { return id; }
    public int getEvenementId() { return evenementId; }
    public int getEtudiantId() { return etudiantId; }
    public int getOfficerId() { return officerId; }
    public LocalDateTime getScanneLe() { return scanneLe; }
}
