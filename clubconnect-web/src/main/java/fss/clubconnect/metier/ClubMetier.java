package fss.clubconnect.metier;

import fss.clubconnect.dao.ClubDao;
import fss.clubconnect.dao.JpaUtil;
import fss.clubconnect.model.Club;

import java.util.List;

public class ClubMetier {

    public List<Club> lister() {
        return JpaUtil.lire(em -> new ClubDao(em).tous());
    }

    public Club trouver(int id) {
        Club c = JpaUtil.lire(em -> new ClubDao(em).parId(id));
        if (c == null) throw new RessourceIntrouvableException("Club " + id + " introuvable");
        return c;
    }

    public Club creer(Club saisie) {
        Valider.requis(saisie, "club");
        String nom = Valider.texte(saisie.getNom(), "nom", 2, 80);
        return JpaUtil.tx(em -> {
            ClubDao dao = new ClubDao(em);
            if (dao.nomPris(nom, null)) throw new ConflitException("NOM_PRIS", "Un club s'appelle déjà « " + nom + " »");
            Club c = new Club(nom, saisie.getDescription());
            dao.ajouter(c);
            return c;
        });
    }

    public Club modifier(int id, Club saisie) {
        Valider.requis(saisie, "club");
        String nom = Valider.texte(saisie.getNom(), "nom", 2, 80);
        return JpaUtil.tx(em -> {
            ClubDao dao = new ClubDao(em);
            Club c = dao.parId(id);
            if (c == null) throw new RessourceIntrouvableException("Club " + id + " introuvable");
            if (dao.nomPris(nom, id)) throw new ConflitException("NOM_PRIS", "Un club s'appelle déjà « " + nom + " »");
            c.setNom(nom);
            c.setDescription(saisie.getDescription());
            return c;
        });
    }

    public void supprimer(int id) {
        JpaUtil.txVoid(em -> {
            ClubDao dao = new ClubDao(em);
            Club c = dao.parId(id);
            if (c == null) throw new RessourceIntrouvableException("Club " + id + " introuvable");
            if (dao.nbEvenements(id) > 0) {
                throw new ConflitException("CLUB_UTILISE", "Ce club a encore des événements : supprimez-les d'abord");
            }
            dao.supprimer(c);
        });
    }
}
