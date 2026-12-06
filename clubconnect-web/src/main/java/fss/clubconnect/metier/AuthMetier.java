package fss.clubconnect.metier;

import fss.clubconnect.dao.JpaUtil;
import fss.clubconnect.dao.UtilisateurDao;
import fss.clubconnect.model.Utilisateur;

public class AuthMetier {

    public record Connexion(String jeton, Utilisateur utilisateur) { }

    public Connexion connecter(String nom, String motDePasse) {
        if (nom == null || nom.isBlank() || motDePasse == null || motDePasse.isEmpty()) {
            throw new DonneeInvalideException("Nom et mot de passe obligatoires");
        }
        Utilisateur u = JpaUtil.lire(em -> new UtilisateurDao(em).parNom(nom.trim()));
        if (u == null || !MotDePasse.verifier(motDePasse, u.getMotDePasse())) {
            // même message dans les deux cas : on ne révèle pas si le nom existe
            throw new AuthentificationException("Nom ou mot de passe incorrect");
        }
        return new Connexion(JwtService.creer(u.getId(), u.getNom(), u.getRole()), u);
    }
}
