package fss.clubconnect.metier;

import java.time.LocalDateTime;

/** Données saisies pour créer ou modifier un événement (REST, SOAP). */
public class EvenementSaisie {
    public String titre;
    public String description;
    public Integer clubId;
    public Integer salleId;
    public LocalDateTime debut;
    public LocalDateTime fin;
    public Integer capacite;

    public EvenementSaisie() { }

    public EvenementSaisie(String titre, Integer clubId, Integer salleId, LocalDateTime debut, LocalDateTime fin, Integer capacite) {
        this.titre = titre;
        this.clubId = clubId;
        this.salleId = salleId;
        this.debut = debut;
        this.fin = fin;
        this.capacite = capacite;
    }
}
