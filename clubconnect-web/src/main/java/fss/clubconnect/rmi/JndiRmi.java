package fss.clubconnect.rmi;

import fss.clubconnect.Config;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Contexte JNDI du registre RMI (jndi-rmi.properties ; RMI_URL le remplace si définie). */
public final class JndiRmi {

    private JndiRmi() { }

    public static Context contexte() throws NamingException {
        Properties p = new Properties();
        try (InputStream in = JndiRmi.class.getResourceAsStream("/jndi-rmi.properties")) {
            if (in == null) throw new IllegalStateException("jndi-rmi.properties absent du classpath");
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de jndi-rmi.properties impossible", e);
        }
        String url = Config.get("RMI_URL", null);
        if (url != null) p.setProperty(Context.PROVIDER_URL, url);
        return new InitialContext(p);
    }

    /** Lookup JNDI de l'objet distant, comme le fait la borne de scan. */
    public static ClubService clubService() throws NamingException {
        Context ctx = contexte();
        try {
            return (ClubService) ctx.lookup(ClubService.NOM_JNDI);
        } finally {
            ctx.close();
        }
    }
}
