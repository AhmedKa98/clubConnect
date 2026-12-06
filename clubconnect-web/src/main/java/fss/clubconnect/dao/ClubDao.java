package fss.clubconnect.dao;

import fss.clubconnect.model.Club;
import jakarta.persistence.EntityManager;

import java.util.List;

public class ClubDao {

    private final EntityManager em;

    public ClubDao(EntityManager em) { this.em = em; }

    public List<Club> tous() {
        return em.createQuery("select c from Club c order by c.nom", Club.class).getResultList();
    }

    public Club parId(int id) { return em.find(Club.class, id); }

    public boolean nomPris(String nom, Integer saufId) {
        return em.createQuery("select count(c) from Club c where lower(c.nom) = lower(:n) and (:id is null or c.id <> :id)", Long.class)
                .setParameter("n", nom).setParameter("id", saufId).getSingleResult() > 0;
    }

    public long nbEvenements(int clubId) {
        return em.createQuery("select count(e) from Evenement e where e.club.id = :id", Long.class)
                .setParameter("id", clubId).getSingleResult();
    }

    public void ajouter(Club c) { em.persist(c); }

    public void supprimer(Club c) { em.remove(c); }
}
