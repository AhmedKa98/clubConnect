package fss.clubconnect.dao;

import fss.clubconnect.model.Salle;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import java.util.List;

public class SalleDao {

    private final EntityManager em;

    public SalleDao(EntityManager em) { this.em = em; }

    public List<Salle> toutes() {
        return em.createQuery("select s from Salle s order by s.nom", Salle.class).getResultList();
    }

    public Salle parId(int id) { return em.find(Salle.class, id); }

    /** SELECT ... FOR UPDATE : bloque la ligne de la salle jusqu'à la fin de la transaction. */
    public Salle parIdVerrouillee(int id) { return em.find(Salle.class, id, LockModeType.PESSIMISTIC_WRITE); }

    public boolean nomPris(String nom, Integer saufId) {
        return em.createQuery("select count(s) from Salle s where lower(s.nom) = lower(:n) and (:id is null or s.id <> :id)", Long.class)
                .setParameter("n", nom).setParameter("id", saufId).getSingleResult() > 0;
    }

    public long nbEvenements(int salleId) {
        return em.createQuery("select count(e) from Evenement e where e.salle.id = :id", Long.class)
                .setParameter("id", salleId).getSingleResult();
    }

    public void ajouter(Salle s) { em.persist(s); }

    public void supprimer(Salle s) { em.remove(s); }
}
