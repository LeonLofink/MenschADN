package my_project.model;

import my_project.zug.ZugLogik;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiPredicate;

/** Gemeinsame Zugverarbeitung. Aufgerufen vom Server oder direkt vom lokalen Fenster. */
public final class ZugPartie {
    private static final AtomicLong nummern = new AtomicLong();
    private final ZugLogik logik;
    private final BiPredicate<Integer, ZugLogik> nachBewegung;
    private long stand = nummern.getAndIncrement();
    private int letzteBahn = -1;
    private boolean gesperrt;

    ZugPartie(boolean[] belegt, int ersteBahn, BiPredicate<Integer, ZugLogik> nachBewegung) {
        logik = new ZugLogik(belegt, ersteBahn);
        this.nachBewegung = nachBewegung;
    }

    public static ZugPartie lokal(int anzahl) {
        if (anzahl < 2 || anzahl > 4) throw new IllegalArgumentException("2 bis 4 Spieler nötig");
        // Zu zweit sitzen sich die Spieler wie im Netzwerkspiel gegenüber.
        boolean[] belegt = {true, anzahl >= 3, true, anzahl == 4};
        return new ZugPartie(belegt, 0, (bahn, zustand) -> false);
    }

    int getAmZug() { return logik.getAmZug(); }

    /** Das gemeinsame Fenster wechselt nach dem Zug auf den jetzt aktiven Spieler. */
    public String lokalAusfuehren(String befehl) {
        ausfuehren(getAmZug(), befehl);
        return standFuer(getAmZug());
    }

    boolean ausfuehren(int bahn, String befehl) {
        if (gesperrt) return false;
        // Der Stand schützt vor verspäteten oder doppelt gesendeten Aktionen.
        if (befehl.equals("ZUG|W|" + stand)) {
            if (!logik.wuerfeln(bahn)) return false;
            letzteBahn = bahn;
        } else {
            int figur = 0;
            while (figur < 4 && !befehl.equals("ZUG|F|" + stand + "|" + figur)) figur++;
            if (figur == 4 || !logik.bewegen(bahn, figur)) return false;
            gesperrt = nachBewegung.test(bahn, logik);
        }
        stand = nummern.getAndIncrement();
        return true;
    }

    void sperren() {
        gesperrt = true;
        stand = nummern.getAndIncrement();
    }

    String standFuer(int bahn) {
        StringBuilder positionen = new StringBuilder();
        for (int b = 0; b < 4; b++) {
            for (int f = 0; f < 4; f++) {
                if (positionen.length() > 0) positionen.append(',');
                positionen.append(logik.istBesetzt(b) ? logik.getFeld(b, f) : -1);
            }
        }
        String erlaubt = "";
        if (!gesperrt) {
            if (logik.darfWuerfeln(bahn)) erlaubt = "W";
            for (int f = 0; f < 4; f++) {
                if (logik.darfZiehen(bahn, f)) erlaubt += f;
            }
        }
        return "ZUG|S|" + stand + "|" + bahn + "|" + (gesperrt ? -1 : getAmZug())
                + "|" + letzteBahn + "|" + logik.getLetzterWurf() + "|" + logik.getVersuch()
                + "|" + erlaubt + "|" + positionen;
    }
}