package fss.clubconnect.soapdemo;

import fss.clubconnect.soap.client.ReservationRequest;
import fss.clubconnect.soap.client.SalleFault;
import fss.clubconnect.soap.client.SalleService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Test T13 : 50 réservations SIMULTANÉES du même créneau, contre le serveur réel (MySQL).
 * Attendu : 1 succès, 49 SOAP Fault CONFLIT (verrou pessimiste + transaction + synchronized).
 * Lancement : java -cp clients/soap-client/target/soap-client.jar fss.clubconnect.soapdemo.TestCharge [url] [nbThreads]
 */
public final class TestCharge {

    private TestCharge() { }

    public static void main(String[] args) throws Exception {
        String url = Proxy.url(args);
        int n = args.length > 1 ? Integer.parseInt(args[1]) : 50;
        SalleService premier = Proxy.creer(url);
        int salleId = premier.getSalles().get(0).getId();
        LocalDateTime debut = LocalDate.now().plusDays(ThreadLocalRandom.current().nextInt(400, 4000)).atTime(14, 0);

        // un proxy par thread : un port JAX-WS n'est pas garanti thread-safe
        List<SalleService> proxys = new ArrayList<>();
        for (int i = 0; i < n; i++) proxys.add(Proxy.creer(url));

        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<String>> resultats = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            final int num = i;
            resultats.add(pool.submit(() -> {
                ReservationRequest d = new ReservationRequest();
                d.setTitre("Charge " + num);
                d.setClubId(1);
                d.setSalleId(salleId);
                d.setDebut(debut.toString());
                d.setFin(debut.plusHours(2).toString());
                depart.await(); // tous les threads partent en même temps
                try {
                    proxys.get(num).reserverSalle(d);
                    return "OK";
                } catch (SalleFault f) {
                    return f.getFaultInfo().getCode();
                }
            }));
        }
        long t0 = System.currentTimeMillis();
        depart.countDown();
        int ok = 0, conflits = 0, autres = 0;
        for (Future<String> f : resultats) {
            String r = f.get();
            if ("OK".equals(r)) ok++;
            else if ("CONFLIT".equals(r)) conflits++;
            else autres++;
        }
        pool.shutdown();
        System.out.printf("%d réservations simultanées de la salle %d le %s : %d succès, %d conflits, %d autres (%d ms)%n",
                n, salleId, debut, ok, conflits, autres, System.currentTimeMillis() - t0);
        System.out.println(ok == 1 ? "=> RÉUSSI : aucune double réservation" : "=> ÉCHEC : double réservation !");
        if (ok != 1) System.exit(1);
    }
}
