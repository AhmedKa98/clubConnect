package fss.clubconnect.jms;

import fss.clubconnect.Config;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Contexte JNDI d'ActiveMQ, construit à partir de jndi-jms.properties.
 * On ne s'appuie pas sur un jndi.properties global : RMI et JMS utilisent deux
 * fournisseurs JNDI différents, chacun a donc son propre InitialContext(Properties).
 * La variable d'environnement JMS_URL remplace l'URL du broker si elle est définie.
 */
public final class JndiJms {

    public static final String FABRIQUE = "ConnectionFactory";
    public static final String TOPIC = "notifications";

    private JndiJms() { }

    public static Properties proprietes() {
        Properties p = new Properties();
        try (InputStream in = JndiJms.class.getResourceAsStream("/jndi-jms.properties")) {
            if (in == null) throw new IllegalStateException("jndi-jms.properties absent du classpath");
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de jndi-jms.properties impossible", e);
        }
        String url = Config.get("JMS_URL", null);
        if (url != null) p.setProperty(Context.PROVIDER_URL, url);
        return p;
    }

    public static Context contexte() throws NamingException {
        return new InitialContext(proprietes());
    }
}
