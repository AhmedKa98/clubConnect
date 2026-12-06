package fss.clubconnect.dao;

import fss.clubconnect.model.Notification;
import jakarta.persistence.EntityManager;

import java.util.List;

public class NotificationDao {

    private final EntityManager em;

    public NotificationDao(EntityManager em) { this.em = em; }

    public void ajouter(Notification n) { em.persist(n); }

    /** Notifications pour tous (0) ou pour cet étudiant, plus récentes que l'id donné. */
    public List<Notification> depuis(int etudiantId, long apresId) {
        return em.createQuery("select n from Notification n where n.id > :apres"
                        + " and (n.etudiantId = 0 or n.etudiantId = :u) order by n.id", Notification.class)
                .setParameter("apres", apresId).setParameter("u", etudiantId).setMaxResults(50).getResultList();
    }

    public long dernierId() {
        Long max = em.createQuery("select max(n.id) from Notification n", Long.class).getSingleResult();
        return max == null ? 0 : max;
    }
}
