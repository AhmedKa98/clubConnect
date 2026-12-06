package fss.clubconnect.soapdemo;

import fss.clubconnect.soap.client.ReservationRequest;
import fss.clubconnect.soap.client.ReservationResponse;
import fss.clubconnect.soap.client.Salle;
import fss.clubconnect.soap.client.SalleFault;
import fss.clubconnect.soap.client.SalleService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Test T7 : consommation du service SOAP par le proxy généré (wsimport).
 * Lancement : java -jar clients/soap-client/target/soap-client.jar [url du service]
 */
public final class SoapClientDemo {

    private SoapClientDemo() { }

    public static void main(String[] args) throws Exception {
        String url = Proxy.url(args);
        System.out.println("Proxy SOAP créé depuis " + url + "?wsdl\n");
        SalleService proxy = Proxy.creer(url);

        System.out.println("== getSalles() ==");
        for (Salle s : proxy.getSalles()) {
            System.out.printf("  #%d %-18s %-14s %4d places%n", s.getId(), s.getNom(), s.getType(), s.getCapacite());
        }

        // un créneau libre au hasard dans le futur, dans la 1re salle
        int salleId = proxy.getSalles().get(0).getId();
        LocalDateTime debut = LocalDate.now().plusDays(ThreadLocalRandom.current().nextInt(30, 365)).atTime(8, 0);
        LocalDateTime fin = debut.plusHours(2);

        System.out.println("\n== verifierDisponibilite(" + salleId + ", " + debut + ", " + fin + ") ==");
        System.out.println("  disponible = " + proxy.verifierDisponibilite(salleId, debut.toString(), fin.toString()));

        ReservationRequest demande = new ReservationRequest();
        demande.setTitre("Réunion scolarité (SOAP)");
        demande.setClubId(1);
        demande.setSalleId(salleId);
        demande.setDebut(debut.toString());
        demande.setFin(fin.toString());

        System.out.println("\n== reserverSalle() sur le créneau libre ==");
        ReservationResponse r = proxy.reserverSalle(demande);
        System.out.println("  " + r.getMessage() + " (événement #" + r.getEvenement().getId() + ")");

        System.out.println("\n== reserverSalle() sur le MÊME créneau ==");
        try {
            proxy.reserverSalle(demande);
            System.out.println("  ERREUR : la double réservation aurait dû être refusée");
        } catch (SalleFault f) {
            System.out.println("  SOAP Fault reçu : code=" + f.getFaultInfo().getCode() + ", message=" + f.getFaultInfo().getMessage());
        }

        System.out.println("\n== verifierDisponibilite() après réservation ==");
        System.out.println("  disponible = " + proxy.verifierDisponibilite(salleId, debut.toString(), fin.toString()));

        System.out.println("\n== Données invalides : fin avant début ==");
        demande.setFin(debut.minusHours(1).toString());
        try {
            proxy.reserverSalle(demande);
        } catch (SalleFault f) {
            System.out.println("  SOAP Fault reçu : code=" + f.getFaultInfo().getCode() + ", message=" + f.getFaultInfo().getMessage());
        }
    }
}
