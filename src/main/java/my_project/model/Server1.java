package my_project.model;

import KAGO_framework.model.abitur.netz.Server;

/** Alle Aktionen einer Runde werden auf dem Server nacheinander verarbeitet. */
public class Server1 extends Server {
    final Spieler[] player = new Spieler[4];
    int currentPlayer;
    int availablePlayers;
    private final int anzahl;
    private ZugServer zugServer;
    private boolean beendet;

    public Server1(int port, int anzahl) {
        super(port, false);
        if (anzahl != 0 && (anzahl < 2 || anzahl > 4)) {
            super.close();
            throw new IllegalArgumentException("Es sind 2 bis 4 Spieler möglich.");
        }
        this.anzahl = anzahl;
        starteEmpfang();
    }

    @Override
    public synchronized void processNewConnection(String ip, int port) {
        if (beendet) return;
        // Im LAN-Modus wird erst ein Platz belegt, wenn der Client empfangsbereit ist.
        if (anzahl == 0 && availablePlayers < 4) {
            player[availablePlayers++] = new Spieler(ip, port);
        }
    }

    private int finde(String ip, int port) {
        for (int i = 0; i < availablePlayers; i++) {
            if (player[i].isPlayer(ip, port)) return i;
        }
        return -1;
    }

    @Override
    public synchronized void processMessage(String ip, int port, String text) {
        if (beendet) return;
        if (anzahl > 0) {
            int platz = finde(ip, port);
            if (platz == -1) {
                if (!text.equals("ZUG|STATUS")) return;
                if (zugServer != null || availablePlayers >= anzahl) {
                    send(ip, port, "NETZ|VOLL");
                    closeConnection(ip, port);
                    return;
                }
                player[availablePlayers++] = new Spieler(ip, port);
                send(ip, port, "NETZ|FARBE?");
                wartestand();
                return;
            }
            if (text.startsWith("NETZ|FARBE|")) {
                farbeWaehlen(platz, text.substring("NETZ|FARBE|".length()));
                return;
            }
            if (zugServer == null) {
                if (text.equals("ZUG|STATUS") && player[platz].getFarbeHex() == null) {
                    send(ip, port, "NETZ|FARBE?");
                }
                wartestand();
                return;
            }
            if (text.equals("ZUG|STATUS")) farbenSenden(ip, port, bahnen());
        }
        if (zugServer != null && zugServer.empfangen(ip, port, text)) {
            currentPlayer = zugServer.getAmZug();
            return;
        }
        if (anzahl > 0 && text.startsWith("ZUG|")) wartestand();
    }

    private void farbeWaehlen(int platz, String hex) {
        Spieler person = player[platz];
        String ip = person.getIP();
        int port = person.port;
        if (!hex.matches("#[0-9a-fA-F]{6}")) {
            send(ip, port, "NETZ|FARBFEHLER|Ungültiger HEX-Code.");
            return;
        }
        hex = hex.toUpperCase(java.util.Locale.ROOT);
        if (person.getFarbeHex() != null) {
            // Eine Bestätigung ist endgültig; wiederholte Anfragen sind unschädlich.
            send(ip, port, "NETZ|FARBE_OK|" + person.getFarbeHex());
            return;
        }
        for (int i = 0; i < availablePlayers; i++) {
            if (hex.equals(player[i].getFarbeHex())) {
                send(ip, port, "NETZ|FARBFEHLER|Diese Farbe ist bereits vergeben.");
                return;
            }
        }
        person.setFarbeHex(hex);
        send(ip, port, "NETZ|FARBE_OK|" + hex);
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

    private Spieler[] bahnen() {
        Spieler[] bahnen = player.clone();
        if (anzahl == 2) {
            bahnen[2] = bahnen[1];
            bahnen[1] = null;
        }
        return bahnen;
    }

    private void farbenSenden(String ip, int port, Spieler[] bahnen) {
        String text = "NETZ|FARBEN";
        for (Spieler s : bahnen) text += "|" + (s == null ? "-" : s.getFarbeHex());
        send(ip, port, text);
    }

    private int farbBereiteSpieler() {
        int fertig = 0;
        for (int i = 0; i < availablePlayers; i++) {
            if (player[i].getFarbeHex() != null) fertig++;
        }
        return fertig;
    }

    private void wartestand() {
        for (int i = 0; i < availablePlayers; i++) {
            send(player[i].getIP(), player[i].port, "NETZ|WARTEN|" + availablePlayers
                    + "|" + anzahl + "|" + farbBereiteSpieler());
        }
    }

    public synchronized void setZugServer(ZugServer modul) {
        zugServer = modul;
        if (modul != null) {
            currentPlayer = modul.getAmZug();
            modul.aktualisieren();
        }
    }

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

    @Override
    public synchronized void close() {
        if (beendet) return;
        beendet = true;
        super.close();
    }
}