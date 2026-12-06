package fss.clubconnect.xml;

import fss.clubconnect.dao.EvenementDao;
import fss.clubconnect.dao.JpaUtil;
import fss.clubconnect.dao.SalleDao;
import fss.clubconnect.model.Evenement;
import fss.clubconnect.model.Salle;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Construction (DOM) et validation (XSD, JAXP) du planning des salles. */
public final class PlanningXml {

    public static final String NS = "http://fss.tn/clubconnect/planning";
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private PlanningXml() { }

    /** Planning construit depuis la base (GET /api/planning.xml). */
    public static String depuisBase() {
        record Donnees(List<Salle> salles, List<Evenement> evenements) { }
        Donnees d = JpaUtil.lire(em -> new Donnees(new SalleDao(em).toutes(), new EvenementDao(em).chercher(null, null)));
        return construire(d.salles(), d.evenements());
    }

    public static String construire(List<Salle> salles, List<Evenement> evenements) {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            Document doc = f.newDocumentBuilder().newDocument();
            Element racine = doc.createElementNS(NS, "planning");
            racine.setAttribute("genereLe", ISO.format(LocalDateTime.now().withNano(0)));
            doc.appendChild(racine);

            Element es = enfant(doc, racine, "salles", null);
            for (Salle s : salles) {
                Element e = enfant(doc, es, "salle", null);
                e.setAttribute("id", String.valueOf(s.getId()));
                e.setAttribute("type", s.getType().name());
                enfant(doc, e, "nom", s.getNom());
                enfant(doc, e, "capacite", String.valueOf(s.getCapacite()));
                if (s.getEquipements() != null && !s.getEquipements().isBlank()) {
                    enfant(doc, e, "equipements", s.getEquipements());
                }
            }
            Element ee = enfant(doc, racine, "evenements", null);
            for (Evenement ev : evenements) {
                Element e = enfant(doc, ee, "evenement", null);
                e.setAttribute("id", String.valueOf(ev.getId()));
                e.setAttribute("salle", String.valueOf(ev.getSalle().getId()));
                enfant(doc, e, "titre", ev.getTitre());
                enfant(doc, e, "club", ev.getClub().getNom());
                enfant(doc, e, "debut", ISO.format(ev.getDebut().withNano(0)));
                enfant(doc, e, "fin", ISO.format(ev.getFin().withNano(0)));
                enfant(doc, e, "capacite", String.valueOf(ev.getCapacite()));
            }
            return enTexte(doc);
        } catch (ParserConfigurationException | TransformerException e) {
            throw new IllegalStateException("Construction du planning XML impossible", e);
        }
    }

    private static Element enfant(Document doc, Element parent, String nom, String texte) {
        Element e = doc.createElementNS(NS, nom);
        if (texte != null) e.setTextContent(texte);
        parent.appendChild(e);
        return e;
    }

    private static String enTexte(Document doc) throws TransformerException {
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.setOutputProperty(OutputKeys.INDENT, "yes");
        t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        StringWriter w = new StringWriter();
        t.transform(new DOMSource(doc), new StreamResult(w));
        return w.toString();
    }

    public static Schema schema() {
        try {
            URL xsd = PlanningXml.class.getResource("/planning.xsd");
            return SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI).newSchema(xsd);
        } catch (org.xml.sax.SAXException e) {
            throw new IllegalStateException("planning.xsd illisible", e);
        }
    }

    /** Valide le document et renvoie TOUTES les erreurs, avec ligne et colonne (liste vide = valide). */
    public static List<String> valider(Source source) throws java.io.IOException {
        List<String> erreurs = new ArrayList<>();
        Validator v = schema().newValidator();
        v.setErrorHandler(new ErrorHandler() {
            @Override public void warning(SAXParseException e) { }
            @Override public void error(SAXParseException e) { erreurs.add(format(e)); }
            @Override public void fatalError(SAXParseException e) { erreurs.add(format(e)); }
        });
        try {
            v.validate(source);
        } catch (org.xml.sax.SAXException e) {
            if (erreurs.isEmpty()) erreurs.add(e.getMessage());
        }
        return erreurs;
    }

    public static List<String> valider(String xml) throws java.io.IOException {
        return valider(new StreamSource(new StringReader(xml)));
    }

    private static String format(SAXParseException e) {
        return "ligne " + e.getLineNumber() + ", colonne " + e.getColumnNumber() + " : " + e.getMessage();
    }
}
