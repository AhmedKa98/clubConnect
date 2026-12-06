package fss.clubconnect.metier;

import fss.clubconnect.dao.JpaUtil;
import fss.clubconnect.dao.SalleDao;
import fss.clubconnect.model.Salle;
import fss.clubconnect.model.TypeSalle;

import java.util.List;

public class SalleMetier {

    public static final int CAPACITE_MAX = 1000;

    public List<Salle> lister() {
        return JpaUtil.lire(em -> new SalleDao(em).toutes());
    }

    public Salle trouver(int id) {
        Salle s = JpaUtil.lire(em -> new SalleDao(em).parId(id));
        if (s == null) throw new RessourceIntrouvableException("Salle " + id + " introuvable");
        return s;
    }

    private static void valider(Salle s) {
        Valider.requis(s, "salle");
        s.setNom(Valider.texte(s.getNom(), "nom", 2, 80));
        if (s.getCapacite() < 1 || s.getCapacite() > CAPACITE_MAX) {
            throw new DonneeInvalideException("La capacité doit être comprise entre 1 et " + CAPACITE_MAX);
        }
        if (s.getType() == null) s.setType(TypeSalle.SALLE_TD);
    }

    public Salle creer(Salle saisie) {
        valider(saisie);
        return JpaUtil.tx(em -> {
            SalleDao dao = new SalleDao(em);
            if (dao.nomPris(saisie.getNom(), null)) {
                throw new ConflitException("NOM_PRIS", "Une salle s'appelle déjà « " + saisie.getNom() + " »");
            }
            Salle s = new Salle(saisie.getNom(), saisie.getCapacite(), saisie.getType(), saisie.getEquipements());
            dao.ajouter(s);
            return s;
        });
    }

    public Salle modifier(int id, Salle saisie) {
        valider(saisie);
        return JpaUtil.tx(em -> {
            SalleDao dao = new SalleDao(em);
            Salle s = dao.parIdVerrouillee(id);
            if (s == null) throw new RessourceIntrouvableException("Salle " + id + " introuvable");
            if (dao.nomPris(saisie.getNom(), id)) {
                throw new ConflitException("NOM_PRIS", "Une salle s'appelle déjà « " + saisie.getNom() + " »");
            }
            Integer capMaxEvt = em.createQuery("select max(e.capacite) from Evenement e where e.salle.id = :id", Integer.class)
                    .setParameter("id", id).getSingleResult();
            if (capMaxEvt != null && capMaxEvt > saisie.getCapacite()) {
                throw new ConflitException("CAPACITE_INSUFFISANTE",
                        "Un événement prévu dans cette salle attend " + capMaxEvt + " personnes");
            }
            s.setNom(saisie.getNom());
            s.setCapacite(saisie.getCapacite());
            s.setType(saisie.getType());
            s.setEquipements(saisie.getEquipements());
            return s;
        });
    }

    public void supprimer(int id) {
        JpaUtil.txVoid(em -> {
            SalleDao dao = new SalleDao(em);
            Salle s = dao.parIdVerrouillee(id);
            if (s == null) throw new RessourceIntrouvableException("Salle " + id + " introuvable");
            if (dao.nbEvenements(id) > 0) {
                throw new ConflitException("SALLE_UTILISEE", "La salle « " + s.getNom() + " » est utilisée par des événements");
            }
            dao.supprimer(s);
        });
    }
}
