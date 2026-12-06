package fss.clubconnect.metier;

/** Ce que le métier attend de la messagerie ; l'implémentation JMS est dans fss.clubconnect.jms. */
@FunctionalInterface
public interface Notifieur {

    String NOUVEL_EVENEMENT = "NOUVEL_EVENEMENT";
    String POINTS = "POINTS";
    String BADGE = "BADGE";
    String ANNULATION = "ANNULATION";

    /** @param etudiantId 0 = tout le monde */
    void publier(String type, int etudiantId, String message);
}
