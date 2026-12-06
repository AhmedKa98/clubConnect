package fss.clubconnect.dao;

import fss.clubconnect.model.Presence;
import jakarta.persistence.EntityManager;

import java.util.List;

public class PresenceDao {

    private final EntityManager em;

    public PresenceDao(EntityManager em) { this.em = em; }

    public boolean existe(int evenementId, int etudiantId) {
        return em.createQuery("select count(p) from Presence p where p.evenementId = :e and p.etudiantId = :u", Long.class)
                .setParameter("e", evenementId).setParameter("u", etudiantId).getSingleResult() > 0;
    }

    public List<Integer> etudiantsPresents(int evenementId) {
        return em.createQuery("select p.etudiantId from Presence p where p.evenementId = :e", Integer.class)
                .setParameter("e", evenementId).getResultList();
    }

    public void supprimerPourEvenement(int evenementId) {
        em.createQuery("delete from Presence p where p.evenementId = :e").setParameter("e", evenementId).executeUpdate();
    }

    public void ajouter(Presence p) { em.persist(p); }
}
