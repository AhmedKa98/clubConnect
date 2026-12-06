package fss.clubconnect.moniteur;

import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.Session;
import javax.jms.TextMessage;
import javax.jms.Topic;
import javax.jms.TopicSubscriber;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;
import java.util.function.Consumer;

/**
 * Moniteur JMS autonome : abonné DURABLE au topic clubconnect.notifications.
 * Comme l'abonnement est durable (clientID + nom d'abonnement), les messages publiés
 * pendant que le moniteur est arrêté sont livrés à son redémarrage (test T11).
 * Un sélecteur JMS facultatif filtre sur les propriétés (ex. etudiantId = 0 OR etudiantId = 5).
 * <p>
 * Lancement : java -jar moniteur-jms.jar            (interface Swing)
 *             java -jar moniteur-jms.jar --console  (terminal)
 */
public class MoniteurJms {

    public static final String CLIENT_ID = "clubconnect-moniteur";
    public static final String ABONNEMENT = "moniteur";
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Connection connexion;

    /** Récupère la fabrique et le topic par JNDI, puis s'abonne (durable) avec le sélecteur. */
    public void demarrer(String selecteur, Consumer<String[]> recepteur) throws Exception {
        Context ctx = new InitialContext(proprietes());
        ConnectionFactory fabrique;
        Topic topic;
        try {
            fabrique = (ConnectionFactory) ctx.lookup("ConnectionFactory");
            topic = (Topic) ctx.lookup("notifications");
        } finally {
            ctx.close();
        }
        connexion = fabrique.createConnection();
        connexion.setClientID(CLIENT_ID);
        Session session = connexion.createSession(false, Session.AUTO_ACKNOWLEDGE);
        String sel = selecteur == null || selecteur.isBlank() ? null : selecteur.trim();
        TopicSubscriber abonne = session.createDurableSubscriber(topic, ABONNEMENT, sel, false);
        abonne.setMessageListener((Message m) -> {
            try {
                String texte = m instanceof TextMessage tm ? tm.getText() : m.toString();
                recepteur.accept(new String[]{
                        LocalTime.now().format(HEURE),
                        m.getStringProperty("type"),
                        m.propertyExists("etudiantId") ? (m.getIntProperty("etudiantId") == 0 ? "tous" : String.valueOf(m.getIntProperty("etudiantId"))) : "?",
                        texte});
            } catch (JMSException e) {
                recepteur.accept(new String[]{LocalTime.now().format(HEURE), "ERREUR", "", e.getMessage()});
            }
        });
        connexion.start();
    }

    public void arreter() {
        if (connexion != null) {
            try {
                connexion.close();
            } catch (JMSException e) {
                System.err.println("Fermeture JMS : " + e.getMessage());
            }
            connexion = null;
        }
    }

    static Properties proprietes() throws IOException {
        Properties p = new Properties();
        Path local = Path.of("jndi-jms.properties");
        try (InputStream in = Files.exists(local) ? new FileInputStream(local.toFile())
                : MoniteurJms.class.getResourceAsStream("/jndi-jms.properties")) {
            if (in == null) throw new IOException("jndi-jms.properties introuvable");
            p.load(in);
        }
        return p;
    }

    /* ------------------------------ Interface ------------------------------ */

    private static void lancerSwing() {
        JFrame f = new JFrame("ClubConnect · Moniteur JMS (abonné durable)");
        f.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        JPanel racine = new JPanel(new BorderLayout(8, 8));
        racine.setBorder(new EmptyBorder(10, 10, 10, 10));
        f.setContentPane(racine);

        JTextField champSelecteur = new JTextField(28);
        champSelecteur.setToolTipText("Vide = tous les messages. Exemple : etudiantId = 0 OR type = 'BADGE'");
        JButton bouton = new JButton("S'abonner");
        JLabel etat = new JLabel("Non connecté");
        JLabel compteur = new JLabel("0 message");
        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        haut.add(new JLabel("Sélecteur JMS"));
        haut.add(champSelecteur);
        haut.add(bouton);
        haut.add(etat);

        DefaultTableModel modele = new DefaultTableModel(new String[]{"Heure", "Type", "Étudiant", "Message (JSON)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(modele);
        table.getColumnModel().getColumn(0).setMaxWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setMaxWidth(180);
        table.getColumnModel().getColumn(2).setMaxWidth(80);
        JScrollPane defile = new JScrollPane(table);
        defile.setPreferredSize(new Dimension(900, 380));

        racine.add(haut, BorderLayout.NORTH);
        racine.add(defile, BorderLayout.CENTER);
        racine.add(compteur, BorderLayout.SOUTH);

        MoniteurJms moniteur = new MoniteurJms();
        bouton.addActionListener(e -> {
            moniteur.arreter();
            bouton.setEnabled(false);
            etat.setText("Connexion...");
            String sel = champSelecteur.getText();
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() throws Exception {
                    moniteur.demarrer(sel, ligne -> SwingUtilities.invokeLater(() -> {
                        modele.insertRow(0, ligne);
                        compteur.setText(modele.getRowCount() + " message(s)");
                    }));
                    return null;
                }
                @Override protected void done() {
                    bouton.setEnabled(true);
                    try {
                        get();
                        etat.setText("Abonné à clubconnect.notifications" + (sel.isBlank() ? "" : " [" + sel + "]"));
                        bouton.setText("Changer le sélecteur");
                    } catch (Exception ex) {
                        Throwable t = ex.getCause() != null ? ex.getCause() : ex;
                        etat.setText("ActiveMQ injoignable : " + t.getMessage());
                    }
                }
            }.execute();
        });
        Runtime.getRuntime().addShutdownHook(new Thread(moniteur::arreter));
        f.pack();
        f.setLocationRelativeTo(null);
        f.setVisible(true);
        bouton.doClick(); // abonnement immédiat : on reçoit ce qui a été publié pendant l'arrêt
    }

    public static void main(String[] args) throws Exception {
        boolean console = GraphicsEnvironment.isHeadless() || (args.length > 0 && "--console".equals(args[0]));
        if (!console) {
            SwingUtilities.invokeLater(MoniteurJms::lancerSwing);
            return;
        }
        String selecteur = args.length > 1 ? args[1] : null;
        MoniteurJms m = new MoniteurJms();
        Runtime.getRuntime().addShutdownHook(new Thread(m::arreter));
        m.demarrer(selecteur, l -> System.out.println("[" + l[0] + "] " + l[1] + " -> " + l[2] + " : " + l[3]));
        System.out.println("Moniteur JMS abonné (durable) à clubconnect.notifications"
                + (selecteur != null ? " avec le sélecteur [" + selecteur + "]" : "") + ". Ctrl+C pour quitter.");
        Thread.currentThread().join();
    }
}
