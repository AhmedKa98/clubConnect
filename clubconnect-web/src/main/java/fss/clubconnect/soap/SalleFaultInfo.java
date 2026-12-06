package fss.clubconnect.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Détail typé du SOAP Fault : code (CONFLIT, SALLE_INTROUVABLE, DONNEE_INVALIDE...) + message. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "salleFaultInfo", propOrder = {"code", "message"})
public class SalleFaultInfo {

    private String code;
    private String message;

    public SalleFaultInfo() { }

    public SalleFaultInfo(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String getCode() { return code; }
    public String getMessage() { return message; }
}
