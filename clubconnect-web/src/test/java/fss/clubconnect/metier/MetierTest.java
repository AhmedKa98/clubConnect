package fss.clubconnect.metier;

import fss.clubconnect.dao.JpaUtil;
import fss.clubconnect.model.Club;
import fss.clubconnect.model.Evenement;
import fss.clubconnect.model.Role;
import fss.clubconnect.model.Salle;
import fss.clubconnect.model.TypeSalle;
import fss.clubconnect.model.Utilisateur;
import fss.clubconnect.rmi.ResultatScan;
import fss.clubconnect.rmi.StatutScan;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** Règles métier sur une base H2 en mémoire (mêmes classes que sur MySQL). */
class MetierTest {

    private static final ClubMetier CLUBS = new ClubMetier();
    private static final SalleMetier SALLES = new SalleMetier();
    private static final EvenementMetier EVTS = new EvenementMetier();
    private static final PresenceMetier PRESENCES = new PresenceMetier();
    private static final AtomicInteger COMPTEUR = new AtomicInteger();

    private static Club club;
    private static String jetonOfficer;

    @BeforeAll
    static void donnees() {
        club = CLUBS.creer(new Club("Club Test", "pour les tests"));
        Utilisateur officer = utilisateur("officer.test", Role.OFFICER);
        jetonOfficer = JwtService.creer(officer.getId(), officer.getNom(), Role.OFFICER);
    }

    private static Utilisateur utilisateur(String nom, Role role) {
        return JpaUtil.tx(em -> {
            Utilisateur u = new Utilisateur(nom, MotDePasse.hacher("x"), role);
            em.persist(u);
            return u;
        });
    }

    private static Salle salle(int capacite) {
        return SALLES.creer(new Salle("Salle " + COMPTEUR.incrementAndGet(), capacite, TypeSalle.SALLE_TD, null));
    }

    private static EvenementSaisie saisie(Salle s, LocalDateTime debut, LocalDateTime fin) {
        return new EvenementSaisie("Événement " + COMPTEUR.incrementAndGet(), club.getId(), s.getId(), debut, fin, null);
    }

    @Test
    void creneauxQuiSeChevauchentSontRefuses() {
        Salle s = salle(30);
        LocalDateTime h10 = LocalDateTime.of(2030, 1, 10, 10, 0);
        EVTS.creer(saisie(s, h10, h10.plusHours(2)));                                   // 10h-12h

        assertThrows(ConflitSalleException.class, () -> EVTS.creer(saisie(s, h10.plusHours(1), h10.plusHours(3)))); // 11h-13h
        assertThrows(ConflitSalleException.class, () -> EVTS.creer(saisie(s, h10.minusHours(1), h10.plusHours(3)))); // englobe
        assertDoesNotThrow(() -> EVTS.creer(saisie(s, h10.plusHours(2), h10.plusHours(3))));  // 12h-13h : bord à bord, OK
        assertDoesNotThrow(() -> EVTS.creer(saisie(salle(30), h10, h10.plusHours(2))));       // autre salle, OK
    }

    @Test
    void modifierUnEvenementNeSeBloquePasLuiMeme() {
        Salle s = salle(30);
        LocalDateTime d = LocalDateTime.of(2030, 2, 1, 9, 0);
        Evenement e = EVTS.creer(saisie(s, d, d.plusHours(2)));
        assertDoesNotThrow(() -> EVTS.modifier(e.getId(), saisie(s, d.plusMinutes(30), d.plusHours(2))));
    }

    @Test
    void validationsEvenement() {
        Salle s = salle(20);
        LocalDateTime d = LocalDateTime.of(2030, 3, 1, 9, 0);
        assertThrows(DonneeInvalideException.class, () -> EVTS.creer(saisie(s, d, d)), "fin = début");
        EvenementSaisie trop = saisie(s, d, d.plusHours(1));
        trop.capacite = 21;
        assertThrows(DonneeInvalideException.class, () -> EVTS.creer(trop), "capacité > salle");
        EvenementSaisie sansClub = saisie(s, d, d.plusHours(1));
        sansClub.clubId = 9999;
        assertThrows(RessourceIntrouvableException.class, () -> EVTS.creer(sansClub));
    }

    @Test
    void salleUtiliseeNePeutPasEtreSupprimee() {
        Salle s = salle(10);
        EVTS.creer(saisie(s, LocalDateTime.of(2030, 4, 1, 9, 0), LocalDateTime.of(2030, 4, 1, 10, 0)));
        ConflitException e = assertThrows(ConflitException.class, () -> SALLES.supprimer(s.getId()));
        assertEquals("SALLE_UTILISEE", e.getCode());
        assertThrows(ConflitException.class, () -> SALLES.creer(new Salle(s.getNom(), 5, TypeSalle.LABO, null)), "nom déjà pris");
    }

    @Test
    void scanPointsEtBadges() {
        Utilisateur etu = utilisateur("etudiant.badges", Role.ETUDIANT);
        LocalDateTime maintenant = LocalDateTime.now();
        List<Evenement> evts = new ArrayList<>();
        for (int i = 0; i < 5; i++) evts.add(EVTS.creer(saisie(salle(50), maintenant.minusMinutes(10), maintenant.plusHours(1))));

        ResultatScan r1 = PRESENCES.scanner(jetonOfficer, evts.get(0).getId(), QrService.generer(etu.getId()));
        assertEquals(StatutScan.OK, r1.getStatut());
        assertEquals(10, r1.getPointsTotal());
        assertEquals("Nouveau", r1.getNouveauBadge());

        ResultatScan doublon = PRESENCES.scanner(jetonOfficer, evts.get(0).getId(), QrService.generer(etu.getId()));
        assertEquals(StatutScan.DEJA_PRESENT, doublon.getStatut());

        ResultatScan r = null;
        for (int i = 1; i < 5; i++) r = PRESENCES.scanner(jetonOfficer, evts.get(i).getId(), QrService.generer(etu.getId()));
        assertEquals(50, r.getPointsTotal());
        assertEquals("Régulier", r.getNouveauBadge());
        assertEquals(List.of("Nouveau", "Régulier"), new ProfilMetier().profil(etu.getId()).badges());
    }

    @Test
    void scanRefuseSiPasOfficerOuHorsCreneau() {
        Utilisateur etu = utilisateur("etudiant.refus", Role.ETUDIANT);
        String jetonEtudiant = JwtService.creer(etu.getId(), etu.getNom(), Role.ETUDIANT);
        LocalDateTime demain = LocalDateTime.now().plusDays(1);
        Evenement futur = EVTS.creer(saisie(salle(50), demain, demain.plusHours(1)));
        String qr = QrService.generer(etu.getId());

        assertEquals(StatutScan.NON_AUTORISE, PRESENCES.scanner(jetonEtudiant, futur.getId(), qr).getStatut());
        assertEquals(StatutScan.HORS_CRENEAU, PRESENCES.scanner(jetonOfficer, futur.getId(), qr).getStatut());
        assertEquals(StatutScan.EVENEMENT_INTROUVABLE, PRESENCES.scanner(jetonOfficer, 999_999, qr).getStatut());
        assertEquals(StatutScan.QR_INVALIDE, PRESENCES.scanner(jetonOfficer, futur.getId(), "1.2.3").getStatut());
    }

    /** T13 dans la JVM : 50 threads réservent le même créneau, un seul doit réussir. */
    @Test
    void cinquanteReservationsSimultanees() throws Exception {
        Salle s = salle(100);
        LocalDateTime d = LocalDateTime.of(2031, 6, 1, 14, 0);
        int n = 50;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<Boolean>> res = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            res.add(pool.submit(() -> {
                depart.await();
                try {
                    EVTS.creer(saisie(s, d, d.plusHours(2)));
                    return true;
                } catch (ConflitSalleException e) {
                    return false;
                }
            }));
        }
        depart.countDown();
        int succes = 0;
        for (Future<Boolean> f : res) if (f.get()) succes++;
        pool.shutdown();
        assertEquals(1, succes, "un seul succès, 49 conflits");
    }
}
