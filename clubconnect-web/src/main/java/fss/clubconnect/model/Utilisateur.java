package fss.clubconnect.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlTransient;

@Entity
@Table(name = "utilisateur")
@XmlRootElement
@XmlAccessorType(XmlAccessType.FIELD)
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 50)
    private String nom;

    /** Format pbkdf2$iterations$sel$hache : jamais renvoyé au client. */
    @JsonIgnore
    @XmlTransient
    @Column(name = "mot_de_passe", nullable = false, length = 200)
    private String motDePasse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Role role;

    @Column(nullable = false)
    private int points;

    @Column(name = "nb_presences", nullable = false)
    private int nbPresences;

    public Utilisateur() { }

    public Utilisateur(String nom, String motDePasse, Role role) {
        this.nom = nom;
        this.motDePasse = motDePasse;
        this.role = role;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }
    public int getNbPresences() { return nbPresences; }
    public void setNbPresences(int nbPresences) { this.nbPresences = nbPresences; }
}
