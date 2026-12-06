package fss.clubconnect.borne;

import fss.clubconnect.rmi.ClubService;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Lookup JNDI de l'objet distant ClubService. Aucune adresse dans le code :
 * tout est dans jndi-rmi.properties (dans le JAR, ou un fichier du même nom
 * placé à côté du JAR, qui est prioritaire).
 */
public final class ServiceDistant {

    private ServiceDistant() { }

    public static Properties proprietes() throws IOException {
        Properties p = new Properties();
        Path local = Path.of("jndi-rmi.properties");
        try (InputStream in = Files.exists(local) ? new FileInputStream(local.toFile())
                : ServiceDistant.class.getResourceAsStream("/jndi-rmi.properties")) {
            if (in == null) throw new IOException("jndi-rmi.properties introuvable");
            p.load(in);
        }
        return p;
    }

    public static ClubService lookup() throws IOException, NamingException {
        Properties p = proprietes();
        Context ctx = new InitialContext(p);
        try {
            return (ClubService) ctx.lookup(ClubService.NOM_JNDI);
        } finally {
            ctx.close();
        }
    }

    public static String url() {
        try {
            return proprietes().getProperty(Context.PROVIDER_URL);
        } catch (IOException e) {
            return "?";
        }
    }
}
