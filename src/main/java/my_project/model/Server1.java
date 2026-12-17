package my_project.model;

import KAGO_framework.model.abitur.netz.Server;

/**
 * Verwaltet Anmeldungen, Farbwahl und Verbindungsabbrüche einer Netzwerkpartie. Die
 * synchronisierten Ereignismethoden verarbeiten die Meldungen mehrerer Clients nacheinander. So
 * können zwei gleichzeitig eingehende Farbwünsche denselben Farbcode nur einmal belegen.
 *
 * <p>Die Reihenfolge der Anmeldung bestimmt zunächst den Platz im Warteraum. Erst
 * {@link #bahnen()} ordnet die Plätze den Bahnen auf dem Brett zu. Für die Züge ist anschließend
 * {@link ZugServer} zuständig.</p>
 */
public class Server1 extends Server {
    final Spieler[] player = new Spieler[4];
    int currentPlayer;
    int availablePlayers;
    private final int anzahl;
    private ZugServer zugServer;
    private boolean beendet;

    /**
     * Öffnet den Serverport und beginnt nach dem Prüfen der Spielerzahl mit der Annahme von
     * Verbindungen.
     *
     * @param port lokaler TCP-Port des Servers
     * @param anzahl geplante Spielerzahl von 2 bis 4 oder 0 für die direkte Aufnahme ohne feste
     *     Spielerzahl
     * @throws IllegalArgumentException wenn die Spielerzahl weder 0 noch 2, 3 oder 4 ist
     */
    public Server1(int port, int anzahl) {
        super(port, false);
        if (anzahl != 0 && (anzahl < 2 || anzahl > 4)) {
            super.close();
            throw new IllegalArgumentException("Es sind 2 bis 4 Spieler möglich.");
        }
        this.anzahl = anzahl;
        starteEmpfang();
    }

    /**
     * Nimmt bei offener Spielerzahl bis zu vier Verbindungen direkt auf. Bei einer festen
     * Spielerzahl reserviert erst die Nachricht {@code ZUG:STATUS} einen Platz, sobald der Client
     * empfangsbereit ist.
     *
     * @param ip Adresse des verbundenen Clients
     * @param port Port dieser Clientverbindung
     */
    @Override
    public synchronized void processNewConnection(String ip, int port) {
        if (beendet) return;
        // Im LAN-Modus wird erst ein Platz belegt, wenn der Client empfangsbereit ist.
        if (anzahl == 0 && availablePlayers < 4) {
            player[availablePlayers++] = new Spieler(ip, port);
        }
    }

    /**
     * Sucht den Absender unter den bereits angemeldeten Teilnehmern.
     *
     * @param ip Adresse des Clients
     * @param port Port dieser Clientverbindung
     * @return Index im Warteraum oder {@code -1} bei einer unbekannten Verbindung
     */
    private int finde(String ip, int port) {
        for (int i = 0; i < availablePlayers; i++) {
            if (player[i].isPlayer(ip, port)) return i;
        }
        return -1;
    }

    /**
     * Ordnet eine Nachricht der Anmeldung, der Farbauswahl oder einer laufenden Partie zu. Eine
     * erste Statusanfrage reserviert bei fester Spielerzahl einen freien Platz. Ist die Runde
     * voll, wird der neue Client nach einer Meldung getrennt.
     *
     * <p>Während der Partie löst eine Statusanfrage auch den erneuten Versand der Bahnenfarben
     * aus. Der Zugserver erhält anschließend den Befehl und prüft, welche Bahn ihn gesendet
     * hat.</p>
     *
     * @param ip Adresse des Absenders
     * @param port Port der sendenden Verbindung
     * @param text vollständige Nachricht des Clients
     */
    @Override
    public synchronized void processMessage(String ip, int port, String text) {
        if (beendet) return;
        if (anzahl > 0) {
            int platz = finde(ip, port);
            if (platz == -1) {
                if (!text.equals("ZUG:STATUS")) return;
                if (zugServer != null || availablePlayers >= anzahl) {
                    send(ip, port, "NETZ:VOLL");
                    closeConnection(ip, port);
                    return;
                }
                player[availablePlayers++] = new Spieler(ip, port);
                send(ip, port, "NETZ:FARBE?");
                wartestand();
                return;
            }
            if (text.startsWith("NETZ:FARBE:")) {
                farbeWaehlen(platz, text.substring("NETZ:FARBE:".length()));
                return;
            }
            if (zugServer == null) {
                if (text.equals("ZUG:STATUS") && player[platz].getFarbeHex() == null) {
                    send(ip, port, "NETZ:FARBE?");
                }
                wartestand();
                return;
            }
            if (text.equals("ZUG:STATUS")) farbenSenden(ip, port, bahnen());
        }
        if (zugServer != null && zugServer.empfangen(ip, port, text)) {
            currentPlayer = zugServer.getAmZug();
            return;
        }
        if (anzahl > 0 && text.startsWith("ZUG:")) wartestand();
    }

    /**
     * Prüft den HEX-Code und vereinheitlicht die Schreibweise vor dem Vergleich. So gelten etwa
     * {@code #ff0000} und {@code #FF0000} als dieselbe Farbe. Eine bereits bestätigte Wahl bleibt
     * bei einer weiteren gültigen Anfrage bestehen.
     *
     * <p>Sobald alle vorgesehenen Teilnehmer eine Farbe haben, sendet der Server die Farbliste an
     * die belegten Bahnen. Erst danach legt er die Zugsteuerung an und lässt den ersten Stand
     * verteilen.</p>
     *
     * @param platz Index des angemeldeten Spielers im Warteraum
     * @param hex gewünschter Farbcode mit führendem {@code #} und sechs Hexadezimalstellen
     */
    private void farbeWaehlen(int platz, String hex) {
        Spieler person = player[platz];
        String ip = person.getIP();
        int port = person.port;
        if (!hex.matches("#[0-9a-fA-F]{6}")) {
            send(ip, port, "NETZ:FARBFEHLER:Ungültiger HEX-Code.");
            return;
        }
        hex = hex.toUpperCase(java.util.Locale.ROOT);
        if (person.getFarbeHex() != null) {
            // Eine Bestätigung ist endgültig; wiederholte Anfragen sind unschädlich.
            send(ip, port, "NETZ:FARBE_OK:" + person.getFarbeHex());
            return;
        }
        for (int i = 0; i < availablePlayers; i++) {
            if (hex.equals(player[i].getFarbeHex())) {
                send(ip, port, "NETZ:FARBFEHLER:Diese Farbe ist bereits vergeben.");
                return;
            }
        }
        person.setFarbeHex(hex);
        send(ip, port, "NETZ:FARBE_OK:" + hex);
        wartestand();
        if (availablePlayers == anzahl && farbBereiteSpieler() == anzahl) {
            Spieler[] bahnen = bahnen();
            // Farben müssen vor dem ersten Zugstand bei jedem Client eintreffen.
            for (Spieler s : bahnen) {
                if (s != null) farbenSenden(s.getIP(), s.port, bahnen);
            }
            setZugServer(new ZugServer(this, bahnen, 0));
        }
    }

    /**
     * Ordnet die Teilnehmer den vier Brettseiten zu. Bei zwei Spielern rückt der zweite Teilnehmer
     * von Index 1 auf die gegenüberliegende Bahn 2. Die Anmeldeliste behält ihre Reihenfolge.
     *
     * @return neues Array in Bahnreihenfolge mit {@code null} für freie Bahnen
     */
    private Spieler[] bahnen() {
        Spieler[] bahnen = player.clone();
        if (anzahl == 2) {
            bahnen[2] = bahnen[1];
            bahnen[1] = null;
        }
        return bahnen;
    }

    /**
     * Sendet die vier Farbwerte in Bahnreihenfolge als Nachricht mit dem Präfix
     * {@code NETZ|FARBEN}. Ein Bindestrich hält den Platz einer freien Bahn offen, damit die
     * folgenden Farben ihren Index behalten.
     *
     * @param ip Adresse des Empfängers
     * @param port Port der Empfängerverbindung
     * @param bahnen Teilnehmer in der Reihenfolge der vier Bahnen
     */
    private void farbenSenden(String ip, int port, Spieler[] bahnen) {
        String text = "NETZ|FARBEN";
        for (Spieler s : bahnen) text += "|" + (s == null ? "-" : s.getFarbeHex());
        send(ip, port, text);
    }

    /**
     * Zählt die Teilnehmer, für die bereits ein Farbcode gespeichert ist.
     *
     * @return Anzahl der bestätigten Farbwahlen
     */
    private int farbBereiteSpieler() {
        int fertig = 0;
        for (int i = 0; i < availablePlayers; i++) {
            if (player[i].getFarbeHex() != null) fertig++;
        }
        return fertig;
    }

    /**
     * Sendet mit {@code NETZ|WARTEN} an alle angemeldeten Clients, wie viele Teilnehmer
     * angemeldet, insgesamt vorgesehen und mit der Farbauswahl fertig sind.
     */
    private void wartestand() {
        for (int i = 0; i < availablePlayers; i++) {
            send(player[i].getIP(), player[i].port, "NETZ|WARTEN|" + availablePlayers
                    + "|" + anzahl + "|" + farbBereiteSpieler());
        }
    }

    /**
     * Verknüpft den Warteraum mit der Zugsteuerung. Bei einem neuen Modul übernimmt der Server die
     * aktive Bahn und lässt den ersten Stand an alle Spieler senden.
     *
     * @param modul Zugsteuerung der Runde oder {@code null} zum Entfernen der Zuordnung
     */
    public synchronized void setZugServer(ZugServer modul) {
        zugServer = modul;
        if (modul != null) {
            currentPlayer = modul.getAmZug();
            modul.aktualisieren();
        }
    }

    /**
     * Entfernt den Teilnehmer und schließt die Lücke in der Anmeldeliste. Vor Spielbeginn wird der
     * Wartestand aktualisiert. Während einer Partie mit fester Spielerzahl erhalten die anderen
     * Clients eine Abbruchmeldung und werden getrennt. Bei offener Spielerzahl wird die Partie
     * gesperrt.
     *
     * @param ip Adresse des getrennten Clients
     * @param port Port der beendeten Verbindung
     */
    @Override
    public synchronized void processClosingConnection(String ip, int port) {
        if (beendet) return;
        int platz = finde(ip, port);
        if (platz < 0) return;
        for (int i = platz; i < availablePlayers - 1; i++) player[i] = player[i + 1];
        player[--availablePlayers] = null;
        if (zugServer == null) {
            if (anzahl > 0) wartestand();
            return;
        }
        if (anzahl == 0) {
            zugServer.getrennt(ip, port);
            return;
        }

        // Die übrigen Clients dürfen keine Züge mehr an eine alte Partie senden.
        zugServer = null;
        currentPlayer = 0;
        while (availablePlayers > 0) {
            Spieler s = player[--availablePlayers];
            player[availablePlayers] = null;
            send(s.getIP(), s.port, "NETZ:ABBRUCH");
            closeConnection(s.getIP(), s.port);
        }
    }

    /**
     * Markiert den Server vor dem Schließen als beendet. Dadurch lösen die folgenden
     * Verbindungsabbrüche keine weiteren Aktionen für die Spielrunde aus.
     */
    @Override
    public synchronized void close() {
        if (beendet) return;
        beendet = true;
        super.close();
    }
}