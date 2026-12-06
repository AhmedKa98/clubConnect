package fss.clubconnect.rest;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import fss.clubconnect.metier.ProfilMetier;
import fss.clubconnect.metier.QrService;
import fss.clubconnect.metier.UtilisateurConnecte;
import fss.clubconnect.model.Notification;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Path("/me")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed({"ETUDIANT", "OFFICER"})
public class MoiResource {

    private final ProfilMetier profil = new ProfilMetier();

    @GET
    public ProfilMetier.Profil moi(@Context SecurityContext sc) {
        return profil.profil(FiltreAuthentification.utilisateur(sc).id());
    }

    /** QR rotatif : contenu signé + image PNG (data URL), renouvelé toutes les 30 s par la page. */
    @GET
    @Path("/qr")
    public Map<String, Object> qr(@Context SecurityContext sc) throws WriterException, IOException {
        UtilisateurConnecte u = FiltreAuthentification.utilisateur(sc);
        String contenu = QrService.generer(u.id());
        BitMatrix matrice = new QRCodeWriter().encode(contenu, BarcodeFormat.QR_CODE, 280, 280);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matrice, "PNG", png);
        return Map.of("qr", contenu,
                "image", "data:image/png;base64," + Base64.getEncoder().encodeToString(png.toByteArray()),
                "secondesRestantes", QrService.secondesRestantes());
    }

    /** Notifications reçues par l'abonné JMS de Tomcat, plus récentes que ?apres=id. */
    @GET
    @Path("/notifications")
    public Map<String, Object> notifications(@Context SecurityContext sc, @QueryParam("apres") @DefaultValue("-1") long apres) {
        if (apres < 0) {
            // première ouverture de la page : on part du dernier message existant
            return Map.of("dernierId", profil.dernierIdNotification(), "notifications", List.of());
        }
        List<Notification> liste = profil.notifications(FiltreAuthentification.utilisateur(sc).id(), apres);
        long dernier = liste.isEmpty() ? apres : liste.get(liste.size() - 1).getId();
        return Map.of("dernierId", dernier, "notifications", liste);
    }
}
