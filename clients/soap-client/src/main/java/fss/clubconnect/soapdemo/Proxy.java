package fss.clubconnect.soapdemo;

import fss.clubconnect.soap.client.SalleService;
import fss.clubconnect.soap.client.SalleService_Service;

import java.net.MalformedURLException;
import java.net.URI;

/** Crée le proxy client à partir du WSDL publié (adresse par défaut ou 1er argument). */
final class Proxy {

    static final String URL_DEFAUT = "http://localhost:8080/clubconnect/ws/salles";

    private Proxy() { }

    static String url(String[] args) {
        return args.length > 0 ? args[0] : URL_DEFAUT;
    }

    static SalleService creer(String url) throws MalformedURLException {
        return new SalleService_Service(URI.create(url + "?wsdl").toURL()).getSallePort();
    }
}
