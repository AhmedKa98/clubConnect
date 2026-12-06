package fss.clubconnect.dao;

import fss.clubconnect.Config;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/** Fabrique JPA unique et aide aux transactions. */
public final class JpaUtil {

    private static volatile EntityManagerFactory emf;

    private JpaUtil() { }

    public static EntityManagerFactory emf() {
        if (emf == null) {
            synchronized (JpaUtil.class) {
                if (emf == null) {
                    Map<String, Object> props = new HashMap<>();
                    props.put("jakarta.persistence.jdbc.url", Config.dbUrl());
                    // dans Tomcat, le DriverManager ne voit pas les pilotes de la webapp : on nomme la classe
                    props.put("jakarta.persistence.jdbc.driver", Config.dbUrl().startsWith("jdbc:h2:")
                            ? "org.h2.Driver" : "com.mysql.cj.jdbc.Driver");
                    props.put("jakarta.persistence.jdbc.user", Config.dbUser());
                    props.put("jakarta.persistence.jdbc.password", Config.dbPass());
                    props.put("hibernate.hbm2ddl.auto", Config.dbDdl());
                    emf = Persistence.createEntityManagerFactory("clubconnect", props);
                }
            }
        }
        return emf;
    }

    /** Exécute le travail dans une transaction : commit si tout va bien, rollback sinon. */
    public static <T> T tx(Function<EntityManager, T> travail) {
        EntityManager em = emf().createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T resultat = travail.apply(em);
            tx.commit();
            return resultat;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public static void txVoid(Consumer<EntityManager> travail) {
        tx(em -> {
            travail.accept(em);
            return null;
        });
    }

    /** Lecture seule, sans transaction explicite. */
    public static <T> T lire(Function<EntityManager, T> lecture) {
        EntityManager em = emf().createEntityManager();
        try {
            return lecture.apply(em);
        } finally {
            em.close();
        }
    }

    public static synchronized void fermer() {
        if (emf != null) {
            emf.close();
            emf = null;
        }
    }
}
