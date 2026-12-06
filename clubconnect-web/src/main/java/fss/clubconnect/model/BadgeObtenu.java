package fss.clubconnect.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "badge_obtenu",
        uniqueConstraints = @UniqueConstraint(name = "uk_badge", columnNames = {"etudiant_id", "badge"}))
public class BadgeObtenu {

    public static final String NOUVEAU = "Nouveau";
    public static final String REGULIER = "Régulier";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "etudiant_id", nullable = false)
    private int etudiantId;

    @Column(nullable = false, length = 30)
    private String badge;

    @Column(name = "obtenu_le", nullable = false)
    private LocalDateTime obtenuLe;

    public BadgeObtenu() { }

    public BadgeObtenu(int etudiantId, String badge, LocalDateTime obtenuLe) {
        this.etudiantId = etudiantId;
        this.badge = badge;
        this.obtenuLe = obtenuLe;
    }

    public Integer getId() { return id; }
    public int getEtudiantId() { return etudiantId; }
    public String getBadge() { return badge; }
    public LocalDateTime getObtenuLe() { return obtenuLe; }
}
