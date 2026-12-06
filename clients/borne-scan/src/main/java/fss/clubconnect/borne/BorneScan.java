package fss.clubconnect.borne;

import fss.clubconnect.rmi.ClubService;
import fss.clubconnect.rmi.ResultatScan;
import fss.clubconnect.rmi.StatutScan;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Borne de scan : client RMI dans une JVM séparée de Tomcat.
 * <ol>
 *   <li>l'officer se connecte (REST /auth/login) et obtient son JWT ;</li>
 *   <li>la borne retrouve ClubService par lookup JNDI dans le registre RMI ;</li>
 *   <li>chaque QR lu (douchette USB, copier-coller ou saisie) déclenche scannerPresence().</li>
 * </ol>
 * Les appels réseau sont faits dans un SwingWorker pour ne jamais geler l'interface.
 * <p>
 * Mode console (tests) : java -jar borne-scan.jar --scan &lt;jwt&gt; &lt;evenementId&gt; &lt;qr&gt;
 */
public class BorneScan extends JFrame {

    private static final Color VERT = new Color(0x1d7a46), ROUGE = new Color(0xb3261e), PRIMAIRE = new Color(0x0f5257);
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JTextField champApi = new JTextField("http://localhost:8080/clubconnect/api", 28);
    private final JTextField champNom = new JTextField("officer.dev", 12);
    private final JPasswordField champMdp = new JPasswordField("officer123", 10);
    private final JComboBox<ClientRest.Evenement> listeEvt = new JComboBox<>();
    private final JTextField champQr = new JTextField(30);
    private final JButton boutonScan = new JButton("Scanner");
    private final JLabel resultat = new JLabel("Connectez-vous pour commencer", SwingConstants.CENTER);
    private final DefaultListModel<String> historique = new DefaultListModel<>();
    private final JLabel statut = new JLabel(" ");

    private ClubService service;
    private String jeton;

    public BorneScan() {
        super("ClubConnect · Borne de scan (client RMI)");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel racine = new JPanel(new BorderLayout(10, 10));
        racine.setBorder(new EmptyBorder(12, 12, 12, 12));
        setContentPane(racine);

        JPanel connexion = new JPanel(new FlowLayout(FlowLayout.LEFT));
        connexion.setBorder(BorderFactory.createTitledBorder("1. Officer"));
        connexion.add(new JLabel("API REST"));
        connexion.add(champApi);
        connexion.add(new JLabel("Nom"));
        connexion.add(champNom);
        connexion.add(new JLabel("Mot de passe"));
        connexion.add(champMdp);
        JButton boutonConnexion = new JButton("Se connecter");
        connexion.add(boutonConnexion);

        JPanel scan = new JPanel(new GridBagLayout());
        scan.setBorder(BorderFactory.createTitledBorder("2. Scan"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; scan.add(new JLabel("Événement"), c);
        c.gridx = 1; c.weightx = 1; scan.add(listeEvt, c);
        c.gridx = 0; c.gridy = 1; c.weightx = 0; scan.add(new JLabel("Code du QR"), c);
        c.gridx = 1; c.weightx = 1; scan.add(champQr, c);
        c.gridx = 2; c.weightx = 0; scan.add(boutonScan, c);

        resultat.setOpaque(true);
        resultat.setFont(resultat.getFont().deriveFont(Font.BOLD, 20f));
        resultat.setForeground(Color.WHITE);
        resultat.setBackground(PRIMAIRE);
        resultat.setBorder(new EmptyBorder(24, 12, 24, 12));

        JPanel haut = new JPanel(new BorderLayout(6, 6));
        haut.add(connexion, BorderLayout.NORTH);
        haut.add(scan, BorderLayout.CENTER);
        racine.add(haut, BorderLayout.NORTH);
        racine.add(resultat, BorderLayout.CENTER);
        JList<String> liste = new JList<>(historique);
        JScrollPane defile = new JScrollPane(liste);
        defile.setPreferredSize(new Dimension(600, 150));
        defile.setBorder(BorderFactory.createTitledBorder("Historique"));
        JPanel bas = new JPanel(new BorderLayout());
        bas.add(defile, BorderLayout.CENTER);
        bas.add(statut, BorderLayout.SOUTH);
        racine.add(bas, BorderLayout.SOUTH);

        activerScan(false);
        boutonConnexion.addActionListener(e -> connecter());
        boutonScan.addActionListener(e -> scanner());
        champQr.addActionListener(e -> scanner()); // une douchette envoie « Entrée » après le code

        pack();
        setLocationRelativeTo(null);
        trouverService();
    }

    /** Lookup JNDI au démarrage, hors du thread de l'interface. */
    private void trouverService() {
        statut.setText("Lookup JNDI de ClubService sur " + ServiceDistant.url() + "...");
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() throws Exception {
                service = ServiceDistant.lookup();
                return service.ping();
            }
            @Override protected void done() {
                try {
                    statut.setText("RMI : " + get() + " (" + ServiceDistant.url() + ")");
                } catch (InterruptedException | ExecutionException e) {
                    statut.setText("RMI injoignable : " + cause(e) + ". Tomcat est-il démarré ?");
                    afficher(ROUGE, "Serveur RMI injoignable");
                }
            }
        }.execute();
    }

    private void connecter() {
        ClientRest rest = new ClientRest(champApi.getText().trim());
        String nom = champNom.getText().trim(), mdp = new String(champMdp.getPassword());
        new SwingWorker<List<ClientRest.Evenement>, Void>() {
            @Override protected List<ClientRest.Evenement> doInBackground() throws Exception {
                jeton = rest.connecter(nom, mdp);
                if (service == null) service = ServiceDistant.lookup();
                return rest.evenements();
            }
            @Override protected void done() {
                try {
                    List<ClientRest.Evenement> evts = get();
                    listeEvt.removeAllItems();
                    evts.forEach(listeEvt::addItem);
                    activerScan(true);
                    afficher(PRIMAIRE, "Prêt à scanner");
                    champQr.requestFocusInWindow();
                } catch (InterruptedException | ExecutionException e) {
                    afficher(ROUGE, "Connexion impossible : " + cause(e));
                }
            }
        }.execute();
    }

    private void scanner() {
        ClientRest.Evenement evt = (ClientRest.Evenement) listeEvt.getSelectedItem();
        String qr = champQr.getText().trim();
        if (evt == null || qr.isEmpty() || service == null) return;
        boutonScan.setEnabled(false);
        new SwingWorker<ResultatScan, Void>() {
            @Override protected ResultatScan doInBackground() throws Exception {
                return service.scannerPresence(jeton, evt.id(), qr); // appel distant RMI
            }
            @Override protected void done() {
                boutonScan.setEnabled(true);
                champQr.setText("");
                champQr.requestFocusInWindow();
                try {
                    ResultatScan r = get();
                    boolean ok = r.getStatut() == StatutScan.OK;
                    String texte = ok
                            ? "✔ " + r.getEtudiant() + " : +10 points (" + r.getPointsTotal() + ")"
                              + (r.getNouveauBadge() != null ? " · badge " + r.getNouveauBadge() : "")
                            : "✘ " + r.getStatut() + " : " + r.getMessage();
                    afficher(ok ? VERT : ROUGE, texte);
                    historique.add(0, LocalTime.now().format(HEURE) + "  " + r);
                } catch (InterruptedException | ExecutionException e) {
                    afficher(ROUGE, "Erreur RMI : " + cause(e));
                    service = null;
                    trouverService();
                }
            }
        }.execute();
    }

    private void activerScan(boolean actif) {
        listeEvt.setEnabled(actif);
        champQr.setEnabled(actif);
        boutonScan.setEnabled(actif);
    }

    private void afficher(Color couleur, String texte) {
        resultat.setBackground(couleur);
        resultat.setText("<html><div style='text-align:center'>" + texte.replace("<", "&lt;") + "</div></html>");
    }

    private static String cause(Exception e) {
        Throwable t = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
        return t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 4 && "--scan".equals(args[0])) {
            ClubService s = ServiceDistant.lookup();
            System.out.println(s.scannerPresence(args[1], Integer.parseInt(args[2]), args[3]));
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
                // apparence par défaut
            }
            new BorneScan().setVisible(true);
        });
    }
}
