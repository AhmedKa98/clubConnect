package fss.clubconnect.xml;

import fss.clubconnect.model.Salle;
import fss.clubconnect.model.TypeSalle;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Marshaller;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.namespace.NamespaceContext;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.stream.StreamSource;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import java.io.File;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Iterator;
import java.util.List;

/**
 * Démonstration XML (test T14) :
 *  1. validation XSD d'un document valide puis d'un document volontairement invalide ;
 *  2. trois requêtes XPath ;
 *  3. objet Java -> XML -> objet Java avec JAXB.
 * Lancement depuis la racine du dépôt : mvn -q -pl clubconnect-web exec:java
 */
public final class XmlDemo {

    private XmlDemo() { }

    public static void main(String[] args) throws Exception {
        String dossier = args.length > 0 ? args[0] : "xml";
        File valide = new File(dossier, "planning.xml");
        File invalide = new File(dossier, "planning-invalide.xml");

        titre("1. Validation XSD");
        afficherValidation(valide);
        afficherValidation(invalide);

        titre("2. Requêtes XPath sur " + valide.getName());
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        Document doc = f.newDocumentBuilder().parse(valide);
        XPath xp = XPathFactory.newInstance().newXPath();
        xp.setNamespaceContext(new Espaces());

        String q1 = "count(/p:planning/p:evenements/p:evenement)";
        System.out.println("[XPath] " + q1 + "\n   => " + ((Double) xp.evaluate(q1, doc, XPathConstants.NUMBER)).intValue() + " événements");

        String q2 = "/p:planning/p:salles/p:salle[p:capacite > 20]/p:nom";
        System.out.println("[XPath] " + q2);
        NodeList grandes = (NodeList) xp.evaluate(q2, doc, XPathConstants.NODESET);
        for (int i = 0; i < grandes.getLength(); i++) System.out.println("   => " + grandes.item(i).getTextContent());

        String q3 = "/p:planning/p:evenements/p:evenement[@salle = /p:planning/p:salles/p:salle[p:nom = 'Labo Info 3']/@id]/p:titre";
        System.out.println("[XPath] " + q3);
        NodeList labo = (NodeList) xp.evaluate(q3, doc, XPathConstants.NODESET);
        for (int i = 0; i < labo.getLength(); i++) System.out.println("   => " + labo.item(i).getTextContent());

        titre("3. JAXB : objet Java -> XML -> objet Java");
        Salle salle = new Salle("Salle de conférence B", 120, TypeSalle.AMPHI, "Micro, écran");
        salle.setId(42);
        JAXBContext ctx = JAXBContext.newInstance(Salle.class);
        Marshaller m = ctx.createMarshaller();
        m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
        StringWriter xml = new StringWriter();
        m.marshal(salle, xml);
        System.out.println(xml);
        Salle relue = (Salle) ctx.createUnmarshaller().unmarshal(new StringReader(xml.toString()));
        System.out.println("Relue : id=" + relue.getId() + ", nom=" + relue.getNom() + ", capacité=" + relue.getCapacite()
                + ", type=" + relue.getType());
    }

    private static void afficherValidation(File fichier) throws java.io.IOException {
        List<String> erreurs = PlanningXml.valider(new StreamSource(fichier));
        if (erreurs.isEmpty()) {
            System.out.println("[OK] " + fichier.getName() + " est valide selon planning.xsd");
        } else {
            System.out.println("[INVALIDE] " + fichier.getName() + " : " + erreurs.size() + " erreur(s)");
            erreurs.forEach(e -> System.out.println("   - " + e));
        }
    }

    private static void titre(String t) {
        System.out.println("\n=== " + t + " ===");
    }

    private static final class Espaces implements NamespaceContext {
        @Override public String getNamespaceURI(String prefix) { return "p".equals(prefix) ? PlanningXml.NS : null; }
        @Override public String getPrefix(String uri) { return PlanningXml.NS.equals(uri) ? "p" : null; }
        @Override public Iterator<String> getPrefixes(String uri) { return List.of("p").iterator(); }
    }

}
