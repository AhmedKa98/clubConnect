package fss.clubconnect.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Notification reçue par l'écouteur JMS de Tomcat et rangée en base pour la page web.
 * etudiantId = 0 signifie « pour tout le monde ».
 */
@Entity
@Table(name = "notification", indexes = @Index(name = "idx_notif_etudiant", columnList = "etudiant_id, id"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "etudiant_id", nullable = false)
    private int etudiantId;

    @Column(nullable = false, length = 30)
    private String type;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "cree_le", nullable = false)
    private LocalDateTime creeLe;

    public Notification() { }

    public Notification(int etudiantId, String type, String message, LocalDateTime creeLe) {
        this.etudiantId = etudiantId;
        this.type = type;
        this.message = message;
        this.creeLe = creeLe;
    }

    public Long getId() { return id; }
    public int getEtudiantId() { return etudiantId; }
    public String getType() { return type; }
    public String getMessage() { return message; }
    public LocalDateTime getCreeLe() { return creeLe; }
}
