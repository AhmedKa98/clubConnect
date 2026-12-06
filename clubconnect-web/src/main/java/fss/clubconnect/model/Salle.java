package fss.clubconnect.model;

import jakarta.persistence.*;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;

/** Salle réservable. Entité JPA et objet JAXB (échangé tel quel par le service SOAP). */
@Entity
@Table(name = "salle")
@XmlRootElement
@XmlAccessorType(XmlAccessType.FIELD)
public class Salle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 80)
    private String nom;

    @Column(nullable = false)
    private int capacite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeSalle type = TypeSalle.SALLE_TD;

    @Column(length = 255)
    private String equipements;

    public Salle() { }

    public Salle(String nom, int capacite, TypeSalle type, String equipements) {
        this.nom = nom;
        this.capacite = capacite;
        this.type = type;
        this.equipements = equipements;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public int getCapacite() { return capacite; }
    public void setCapacite(int capacite) { this.capacite = capacite; }
    public TypeSalle getType() { return type; }
    public void setType(TypeSalle type) { this.type = type; }
    public String getEquipements() { return equipements; }
    public void setEquipements(String equipements) { this.equipements = equipements; }
}
