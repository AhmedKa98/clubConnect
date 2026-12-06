package fss.clubconnect.dao;

import fss.clubconnect.model.Evenement;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class EvenementDao {

    private final EntityManager em;

    public EvenementDao(EntityManager em) { this.em = em; }

    public List<Evenement> chercher(Integer clubId, LocalDate date) {
        StringBuilder jpql = new StringBuilder("select e from Evenement e where 1 = 1");
        if (clubId != null) jpql.append(" and e.club.id = :club");
        if (date != null) jpql.append(" and e.debut < :finJour and e.fin >= :debutJour");
        jpql.append(" order by e.debut");
        TypedQuery<Evenement> q = em.createQuery(jpql.toString(), Evenement.class);
        if (clubId != null) q.setParameter("club", clubId);
        if (date != null) {
            q.setParameter("debutJour", date.atStartOfDay());
            q.setParameter("finJour", date.plusDays(1).atStartOfDay());
        }
        return q.getResultList();
    }

    public Evenement parId(int id) { return em.find(Evenement.class, id); }

    /** Créneaux qui se chevauchent : debut1 < fin2 et debut2 < fin1. */
    public long nbChevauchements(int salleId, LocalDateTime debut, LocalDateTime fin, Integer saufEvenementId) {
        return em.createQuery("select count(e) from Evenement e where e.salle.id = :s"
                        + " and e.debut < :fin and :debut < e.fin and (:sauf is null or e.id <> :sauf)", Long.class)
                .setParameter("s", salleId).setParameter("debut", debut).setParameter("fin", fin)
                .setParameter("sauf", saufEvenementId).getSingleResult();
    }

    public void ajouter(Evenement e) { em.persist(e); }

    public void supprimer(Evenement e) { em.remove(e); }
}
