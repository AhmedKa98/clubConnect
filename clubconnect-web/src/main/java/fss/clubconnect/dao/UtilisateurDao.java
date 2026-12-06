package fss.clubconnect.dao;

import fss.clubconnect.model.BadgeObtenu;
import fss.clubconnect.model.Role;
import fss.clubconnect.model.Utilisateur;
import jakarta.persistence.EntityManager;

import java.util.List;

public class UtilisateurDao {

    private final EntityManager em;

    public UtilisateurDao(EntityManager em) { this.em = em; }

    public Utilisateur parId(int id) { return em.find(Utilisateur.class, id); }

    public Utilisateur parNom(String nom) {
        List<Utilisateur> r = em.createQuery("select u from Utilisateur u where u.nom = :n", Utilisateur.class)
                .setParameter("n", nom).getResultList();
        return r.isEmpty() ? null : r.get(0);
    }

    /** Incrément atomique en SQL : pas de « lire puis écrire » qui perdrait des points en concurrence. */
    public void ajouterPresence(int etudiantId, int points) {
        em.createQuery("update Utilisateur u set u.points = u.points + :p, u.nbPresences = u.nbPresences + 1 where u.id = :id")
                .setParameter("p", points).setParameter("id", etudiantId).executeUpdate();
    }

    public List<Utilisateur> classement(int limite) {
        return em.createQuery("select u from Utilisateur u where u.role = :r order by u.points desc, u.nom", Utilisateur.class)
                .setParameter("r", Role.ETUDIANT).setMaxResults(limite).getResultList();
    }

    /** Rang = 1 + nombre d'étudiants qui ont strictement plus de points. */
    public long rang(int points) {
        return 1 + em.createQuery("select count(u) from Utilisateur u where u.role = :r and u.points > :p", Long.class)
                .setParameter("r", Role.ETUDIANT).setParameter("p", points).getSingleResult();
    }

    public List<BadgeObtenu> badges(int etudiantId) {
        return em.createQuery("select b from BadgeObtenu b where b.etudiantId = :id order by b.obtenuLe", BadgeObtenu.class)
                .setParameter("id", etudiantId).getResultList();
    }

    public void ajouterBadge(BadgeObtenu b) { em.persist(b); }
}
