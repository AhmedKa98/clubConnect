package fss.clubconnect.soap;

import jakarta.xml.ws.WebFault;

/** Exception déclarée dans le WSDL : le client reçoit un SOAP Fault avec un détail SalleFaultInfo. */
@WebFault(name = "SalleFault")
public class SalleFault extends Exception {

    private final SalleFaultInfo faultInfo;

    public SalleFault(String message, SalleFaultInfo faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public SalleFault(String message, SalleFaultInfo faultInfo, Throwable cause) {
        super(message, cause);
        this.faultInfo = faultInfo;
    }

    public SalleFaultInfo getFaultInfo() { return faultInfo; }
}
