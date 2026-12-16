package my_project.model;

import KAGO_framework.model.abitur.netz.Server;
import my_project.zug.ZugLogik;
import java.util.function.BiPredicate;

/** Verbindet die Spieler auf dem Server mit der gemeinsamen ZugPartie. */
public class ZugServer {
    private final Server server;
    private final Spieler[] spieler;
    private final ZugPartie partie;

    public ZugServer(Server server, Spieler[] nachBahn, int ersteBahn) {
        this(server, nachBahn, ersteBahn, (bahn, zustand) -> false);
    }

    public ZugServer(Server server, Spieler[] nachBahn, int ersteBahn,
                     BiPredicate<Integer, ZugLogik> nachBewegung) {
        if (nachBahn.length != 4) {
            throw new IllegalArgumentException("Vier Bahnplätze nötig");
        }
        this.server = server;
        spieler = nachBahn.clone();
        boolean[] belegt = new boolean[4];

        for (int bahn = 0; bahn < 4; bahn++) {
            Spieler person = spieler[bahn];
            if (person != null) {
                // Die erste passende Bahn muss genau diese sein.
                if (findeBahn(person.getIP(), person.port) != bahn) {
                    throw new IllegalArgumentException("Spieler doppelt belegt");
                }
                belegt[bahn] = true;
            }
        }
        partie = new ZugPartie(belegt, ersteBahn, nachBewegung);
    }

    private int findeBahn(String ip, int port) {
        for (int bahn = 0; bahn < 4; bahn++) {
            Spieler person = spieler[bahn];
            if (person != null && person.isPlayer(ip, port)) {
                return bahn;
            }
        }
        return -1;
    }

    // Server1 ruft diese Methode aus processMessage auf.
    public boolean empfangen(String ip, int port, String text) {
        if (!text.startsWith("ZUG|")) {
            return false;
        }
        int bahn = findeBahn(ip, port);
        if (bahn == -1) {
            return true; // Unbekannter Absender darf keine Figur bewegen.
        }

        String[] antwort;
        synchronized (this) {
            if (partie.ausfuehren(bahn, text)) {
                antwort = standFuerAlle();
            } else {
                // Bei einer Nachfrage oder einem ungültigen Zug nur dem Absender antworten.
                antwort = new String[4];
                antwort[bahn] = partie.standFuer(bahn);
            }
        }
        senden(antwort);
        return true;
    }

    private synchronized String[] standFuerAlle() {
        String[] antwort = new String[4];
        for (int bahn = 0; bahn < 4; bahn++) {
            if (spieler[bahn] != null) {
                antwort[bahn] = partie.standFuer(bahn);
            }
        }
        return antwort;
    }

    // Erst den Stand vollständig berechnen, dann über das Netzwerk verschicken.
    private void senden(String[] antwort) {
        for (int bahn = 0; bahn < 4; bahn++) {
            if (antwort[bahn] != null) {
                Spieler person = spieler[bahn];
                server.send(person.getIP(), person.port, antwort[bahn]);
            }
        }
    }

    public void aktualisieren() {
        senden(standFuerAlle());
    }

    public synchronized int getAmZug() {
        return partie.getAmZug();
    }

    public void getrennt(String ip, int port) {
        if (findeBahn(ip, port) != -1) {
            synchronized (this) {
                partie.sperren();
            }
            aktualisieren();
        }
    }
}