package my_project.model;

import KAGO_framework.model.abitur.netz.Server;
import my_project.zug.ZugLogik;
import java.util.function.BiPredicate;

/**
 * Ordnet die Verbindungen der Mitspieler ihren Bahnen zu und vermittelt zwischen dem TCP-Server
 * und einer gemeinsamen {@link ZugPartie}. Die Absenderbahn ergibt sich aus der Verbindung. Jeder
 * Spieler erhält die Aktionen, die für seine eigene Bahn erlaubt sind.
 */
public class ZugServer {
    private final Server server;
    private final Spieler[] spieler;
    private final ZugPartie partie;

    /**
     * Erstellt eine Partie aus vier Bahnplätzen. Eine Verbindung darf nur eine Bahn belegen. Die
     * Prüfung vergleicht jeden Eintrag mit dem ersten Treffer für seine IP-Adresse und seinen
     * Port.
     *
     * @param server Server für den Versand der Spielstände
     * @param nachBahn vier Teilnehmerplätze, freie Bahnen enthalten {@code null}
     * @param ersteBahn Index der belegten Bahn, die beginnen soll
     * @throws IllegalArgumentException bei falscher Arraylänge, doppelter Verbindung oder
     *     ungültiger bzw. freier Startbahn
     */
    public ZugServer(Server server, Spieler[] nachBahn, int ersteBahn) {

        BiPredicate<Integer, ZugLogik> nachBewegung =
                (bahn, zustand) -> false;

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

    /**
     * Sucht die Kombination aus IP-Adresse und Port in der festen Bahnbelegung dieser Runde.
     *
     * @param ip Adresse des Absenders
     * @param port Port der Clientverbindung
     * @return zugewiesener Bahnindex oder {@code -1} bei einer unbekannten Verbindung
     */
    private int findeBahn(String ip, int port) {
        for (int bahn = 0; bahn < 4; bahn++) {
            Spieler person = spieler[bahn];
            if (person != null && person.isPlayer(ip, port)) {
                return bahn;
            }
        }
        return -1;
    }

    /**
     * Erkennt Zugnachrichten am Präfix {@code ZUG:} und ermittelt die Bahn des Absenders. Nach
     * einer Änderung erhalten alle Teilnehmer einen neuen Stand. Bei einer Nachfrage oder einem
     * abgelehnten Zug erhält nur der Absender seinen Stand. Unbekannte Absender werden ignoriert.
     *
     * <p>Das Ausführen und Zusammenstellen der Antworten geschieht unter derselben Sperre. Der
     * Versand folgt anschließend, damit während der Berechnung kein zweiter Zug den Zustand ändern
     * kann.</p>
     *
     * @param ip Adresse des Absenders
     * @param port Port der Clientverbindung
     * @param text eingegangene Nachrichtenzeile
     * @return {@code true} bei einer Zugnachricht, auch wenn sie keine gültige Aktion auslöst
     */
    public boolean empfangen(String ip, int port, String text) {
        if (!text.startsWith("ZUG:")) {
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

    /**
     * Erstellt aus demselben Spielzustand für jeden Teilnehmer eine eigene Antwort mit seinen
     * erlaubten Aktionen.
     *
     * @return vier Nachrichten in Bahnreihenfolge, für freie Bahnen jeweils {@code null}
     */
    private synchronized String[] standFuerAlle() {
        String[] antwort = new String[4];
        for (int bahn = 0; bahn < 4; bahn++) {
            if (spieler[bahn] != null) {
                antwort[bahn] = partie.standFuer(bahn);
            }
        }
        return antwort;
    }

    /**
     * Sendet jede vorbereitete Antwort nur an die zugehörige Verbindung. Einträge ohne Antwort
     * werden übersprungen.
     *
     * @param antwort Nachrichten nach Bahnindex, {@code null} bedeutet kein Versand an diese Bahn
     */
    private void senden(String[] antwort) {
        for (int bahn = 0; bahn < 4; bahn++) {
            if (antwort[bahn] != null) {
                Spieler person = spieler[bahn];
                server.send(person.getIP(), person.port, antwort[bahn]);
            }
        }
    }

    /** Verteilt den aktuellen Stand an alle belegten Bahnen, etwa beim Start der Runde. */
    public void aktualisieren() {
        senden(standFuerAlle());
    }

    /**
     * Fragt die aktive Bahn der gemeinsamen Partie ab.
     *
     * @return Bahnindex laut Zuglogik
     */
    public synchronized int getAmZug() {
        return partie.getAmZug();
    }

    /**
     * Sperrt die Partie, falls die getrennte Verbindung einem Teilnehmer gehört, und verteilt den
     * gesperrten Stand.
     *
     * @param ip Adresse des getrennten Clients
     * @param port Port der beendeten Verbindung
     */
    public void getrennt(String ip, int port) {
        if (findeBahn(ip, port) != -1) {
            synchronized (this) {
                partie.sperren();
            }
            aktualisieren();
        }
    }
}