package my_project.model;

import KAGO_framework.model.abitur.netz.Server;
import my_project.zug.ZugLogik;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiPredicate;

/** Verarbeitet nur ZUG-Nachrichten. Die Spielleitung liefert die bereits belegten Bahnen. */
public final class ZugServer {
    private final Server server;
    private final Spieler[] spieler;
    private final ZugLogik logik;
    private final BiPredicate<Integer, ZugLogik> nachBewegung;
    // Auch ein später neu angebundenes Modul erhält eine frische Standnummer.
    private static final AtomicLong nummern = new AtomicLong();
    private long stand = nummern.getAndIncrement();
    private int letzteBahn = -1;
    private boolean gesperrt;

    public ZugServer(Server server, Spieler[] nachBahn, int ersteBahn) {
        this(server, nachBahn, ersteBahn, (bahn, zustand) -> false);
    }

    /** Die externe Gewinnkontrolle kann mit true weitere Eingaben sperren. */
    public ZugServer(Server server, Spieler[] nachBahn, int ersteBahn,
                     BiPredicate<Integer, ZugLogik> nachBewegung) {
        if (nachBahn.length != 4) throw new IllegalArgumentException("Vier Bahnplätze nötig");
        this.server = server;
        this.spieler = nachBahn.clone();
        this.nachBewegung = nachBewegung;
        boolean[] belegt = new boolean[4];
        for (int b = 0; b < 4; b++) {
            belegt[b] = spieler[b] != null;
            if (!belegt[b]) continue;
            for (int i = 0; i < b; i++) {
                if (spieler[i] != null && spieler[i].isPlayer(spieler[b].getIP(), spieler[b].port)) {
                    throw new IllegalArgumentException("Spieler doppelt belegt");
                }
            }
        }
        logik = new ZugLogik(belegt, ersteBahn);
    }

    public synchronized int getAmZug() { return logik.getAmZug(); }

    public boolean empfangen(String ip, int port, String text) {
        if (!text.startsWith("ZUG|")) return false;
        int bahn = findeBahn(ip, port);
        if (bahn < 0) return true;
        String[] antwort;
        synchronized (this) {
            // Der Client sendet nur die Aktion und den Stand, den er gerade sieht.
            // Eine verspätete Auswahl oder ein Doppelklick zählt nicht doppelt.
            boolean geaendert = false;
            if (!gesperrt && text.equals("ZUG|W|" + stand)) {
                geaendert = logik.wuerfeln(bahn);
                if (geaendert) letzteBahn = bahn;
            } else if (!gesperrt && text.startsWith("ZUG|F|")) {
                for (int f = 0; f < 4; f++) {
                    if (text.equals("ZUG|F|" + stand + "|" + f)) {
                        geaendert = logik.bewegen(bahn, f);
                        if (geaendert) gesperrt = nachBewegung.test(bahn, logik);
                        break;
                    }
                }
            }
            if (geaendert) stand = nummern.getAndIncrement();
            // Auch bei ZUG|STATUS oder einem ungültigen Befehl erhält der
            // Absender den gültigen Stand zurück.
            antwort = antworten(geaendert ? -1 : bahn);
        }
        senden(antwort);
        return true;
    }

    public void aktualisieren() {
        String[] antwort;
        synchronized (this) { antwort = antworten(-1); }
        senden(antwort);
    }

    /** Bei Verbindungsverlust keine weiteren Züge mit veralteter Belegung zulassen. */
    public void getrennt(String ip, int port) {
        if (findeBahn(ip, port) == -1) return;
        synchronized (this) {
            gesperrt = true;
            stand = nummern.getAndIncrement();
        }
        aktualisieren();
    }

    private int findeBahn(String ip, int port) {
        for (int b = 0; b < 4; b++) {
            if (spieler[b] != null && spieler[b].isPlayer(ip, port)) return b;
        }
        return -1;
    }

    private String[] antworten(int nurBahn) {
        StringBuilder positionen = new StringBuilder();
        for (int b = 0; b < 4; b++) {
            for (int f = 0; f < 4; f++) {
                if (positionen.length() > 0) positionen.append(',');
                positionen.append(spieler[b] == null ? -1 : logik.getFeld(b, f));
            }
        }
        String[] antwort = new String[4];
        for (int b = 0; b < 4; b++) {
            if (spieler[b] == null || (nurBahn != -1 && b != nurBahn)) continue;
            String erlaubt = "";
            if (!gesperrt) {
                if (logik.darfWuerfeln(b)) erlaubt = "W";
                for (int f = 0; f < 4; f++) {
                    if (logik.darfZiehen(b, f)) erlaubt += f;
                }
            }
            antwort[b] = "ZUG|S|" + stand + "|" + b + "|" + (gesperrt ? -1 : logik.getAmZug())
                    + "|" + letzteBahn + "|" + logik.getLetzterWurf() + "|" + logik.getVersuch()
                    + "|" + erlaubt + "|" + positionen;
        }
        return antwort;
    }

    private void senden(String[] antwort) {
        for (int b = 0; b < 4; b++) {
            if (antwort[b] != null) server.send(spieler[b].getIP(), spieler[b].port, antwort[b]);
        }
    }
}