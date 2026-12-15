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

    // Die vorhandene ZugDemo und ein externer Spielstart können die Bahnen selbst zuordnen.
    public Server1(int port) {
        this(port, 0);
    }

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
        if (anzahl > 0 && finde(ip, port) == -1) {
            if (!text.equals("ZUG|STATUS")) return;
            if (zugServer != null || availablePlayers >= anzahl) {
                send(ip, port, "NETZ|VOLL");
                closeConnection(ip, port);
                return;
            }
            player[availablePlayers++] = new Spieler(ip, port);
            System.out.println("Verbunden: " + availablePlayers + " von " + anzahl);
            if (availablePlayers == anzahl) {
                // Vorläufige Zuordnung für den LAN-Betrieb. Bei zwei Spielern gegenüber.
                Spieler[] bahnen = player.clone();
                if (anzahl == 2) {
                    bahnen[2] = bahnen[1];
                    bahnen[1] = null;
                }
                setZugServer(new ZugServer(this, bahnen, 0));
                return;
            }
        }
        if (zugServer != null && zugServer.empfangen(ip, port, text)) {
            currentPlayer = zugServer.getAmZug();
            return;
        }
        if (anzahl > 0 && text.startsWith("ZUG|")) wartestand();
    }

    private void wartestand() {
        for (int i = 0; i < availablePlayers; i++) {
            send(player[i].getIP(), player[i].port, "NETZ|WARTEN|" + availablePlayers + "|" + anzahl);
        }
    }

    public synchronized void setZugServer(ZugServer modul) {
        zugServer = modul;
        if (modul != null) {
            currentPlayer = modul.getAmZug();
            modul.aktualisieren();
        }
    }

    public synchronized void nextPlayer() {
        if (zugServer == null && availablePlayers > 0) {
            currentPlayer = (currentPlayer + 1) % availablePlayers;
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
            send(s.getIP(), s.port, "NETZ|ABBRUCH");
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