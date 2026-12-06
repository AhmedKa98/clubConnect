package fss.clubconnect.soap;

import fss.clubconnect.metier.ConflitSalleException;
import fss.clubconnect.metier.EvenementMetier;
import fss.clubconnect.metier.EvenementSaisie;
import fss.clubconnect.metier.MetierException;
import fss.clubconnect.metier.RessourceIntrouvableException;
import fss.clubconnect.metier.SalleMetier;
import fss.clubconnect.model.Evenement;
import fss.clubconnect.model.LocalDateTimeAdapter;
import fss.clubconnect.model.Salle;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service SOAP de réservation des salles, destiné aux systèmes externes (ex. scolarité).
 * WSDL : /clubconnect/ws/salles?wsdl — XSD généré : ?xsd=1.
 * Façade mince : la règle de non-conflit est celle du métier, partagée avec REST.
 */
@WebService(serviceName = "SalleService", portName = "SallePort",
        targetNamespace = "http://soap.clubconnect.fss/")
public class SalleService {

    private static final Logger LOG = Logger.getLogger(SalleService.class.getName());

    private final SalleMetier salles = new SalleMetier();
    private final EvenementMetier evenements = new EvenementMetier();
    private final LocalDateTimeAdapter dates = new LocalDateTimeAdapter();

    @WebMethod(operationName = "getSalles")
    @WebResult(name = "salle")
    public List<Salle> getSalles() {
        return salles.lister();
    }

    /** Vrai si la salle est libre entre debut et fin (format 2026-12-05T14:00:00). */
    @WebMethod(operationName = "verifierDisponibilite")
    @WebResult(name = "disponible")
    public boolean verifierDisponibilite(@WebParam(name = "salleId") int salleId,
                                         @WebParam(name = "debut") String debut,
                                         @WebParam(name = "fin") String fin) throws SalleFault {
        try {
            return evenements.verifierDisponibilite(salleId, date(debut, "debut"), date(fin, "fin"));
        } catch (RuntimeException e) {
            throw fault(e);
        }
    }

    /** Crée l'événement ; SOAP Fault CONFLIT si la salle est déjà prise. */
    @WebMethod(operationName = "reserverSalle")
    @WebResult(name = "reservation")
    public ReservationResponse reserverSalle(@WebParam(name = "demande") ReservationRequest demande) throws SalleFault {
        if (demande == null) {
            throw new SalleFault("Demande vide", new SalleFaultInfo("DONNEE_INVALIDE", "Demande vide"));
        }
        try {
            Evenement e = evenements.creer(new EvenementSaisie(demande.getTitre(), demande.getClubId(),
                    demande.getSalleId(), demande.getDebut(), demande.getFin(), demande.getCapacite()));
            return new ReservationResponse("Salle réservée, événement n°" + e.getId(), e);
        } catch (RuntimeException e) {
            throw fault(e);
        }
    }

    private LocalDateTime date(String valeur, String champ) throws SalleFault {
        try {
            LocalDateTime d = dates.unmarshal(valeur);
            if (d == null) throw new DateTimeParseException("vide", String.valueOf(valeur), 0);
            return d;
        } catch (DateTimeParseException e) {
            String msg = champ + " attendu au format 2026-12-05T14:00:00";
            throw new SalleFault(msg, new SalleFaultInfo("DONNEE_INVALIDE", msg));
        }
    }

    /**
     * Toute erreur devient un SOAP Fault typé déclaré dans le WSDL. On ne joint pas la cause :
     * le client reçoit seulement code + message, jamais une pile d'appels Java.
     */
    private static SalleFault fault(RuntimeException e) {
        String code;
        String message = e.getMessage();
        if (e instanceof ConflitSalleException) code = "CONFLIT";
        else if (e instanceof RessourceIntrouvableException) code = "INTROUVABLE";
        else if (e instanceof MetierException m) code = m.getCode();
        else {
            LOG.log(Level.SEVERE, "Erreur inattendue dans le service SOAP", e);
            code = "ERREUR_SERVEUR";
            message = "Erreur interne du serveur";
        }
        return new SalleFault(message, new SalleFaultInfo(code, message));
    }
}
