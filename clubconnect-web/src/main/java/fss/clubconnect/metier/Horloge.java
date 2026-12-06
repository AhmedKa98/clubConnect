package fss.clubconnect.metier;

import java.time.Clock;
import java.time.LocalDateTime;

/** Heure courante, remplaçable dans les tests. */
public final class Horloge {

    private static Clock clock = Clock.systemDefaultZone();

    private Horloge() { }

    public static LocalDateTime maintenant() { return LocalDateTime.now(clock); }

    static void fixer(Clock c) { clock = c; }
}
