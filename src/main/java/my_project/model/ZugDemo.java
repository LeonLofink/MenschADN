package my_project.model;

import my_project.view.ZugPanel;
import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/** Testaufbau mit zwei lokalen Clients. Keine Anmeldung oder Farbwahl im eigentlichen Spiel. */
public final class ZugDemo {
    private static final class TestServer extends Server1 {
        private volatile my_project.model.ZugServer zuege;

        TestServer(int port) { super(port); }

        @Override public void processNewConnection(String ip, int port) {
            if (!"127.0.0.1".equals(ip) || availablePlayers >= 2) {
                closeConnection(ip, port);
                return;
            }
            super.processNewConnection(ip, port);
            if (availablePlayers == 2 && zuege == null) {
                Spieler[] testplaetze = {player[0], null, player[1], null};
                zuege = new my_project.model.ZugServer(this, testplaetze, 0);
                zuege.aktualisieren();
            }
        }

        @Override public void processMessage(String ip, int port, String text) {
            my_project.model.ZugServer z = zuege;
            if (z != null) z.empfangen(ip, port, text);
        }
    }

    private static final class TestClient extends Client1 {
        private volatile ZugPanel panel;
        TestClient(int port) {
            super("127.0.0.1", port);
            panel = new ZugPanel(this::send);
            panel.standAnfordern();
        }
        @Override public void processMessage(String text) {
            ZugPanel p = panel;
            if (p != null) p.empfangen(text);
        }
    }

    private static int freierPort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) { return socket.getLocalPort(); }
    }

    public static void main(String[] args) throws Exception {
        int port = freierPort();
        TestServer server = new TestServer(port);
        if (!server.isOpen()) throw new IOException("Kein freier Testport");
        TestClient[] clients = new TestClient[2];
        boolean test = args.length > 0 && args[0].equals("--test");
        try {
            SwingUtilities.invokeAndWait(() -> {
                clients[0] = new TestClient(port);
                clients[1] = new TestClient(port);
            });
            ZugPanel links = clients[0].panel;
            ZugPanel rechts = clients[1].panel;
            warten(() -> links.getFeld(0, 0) == 56 && rechts.getFeld(2, 0) == 64);
            if (test) {
                pruefen(clients);
            } else {
                SwingUtilities.invokeAndWait(() -> {
                    JFrame fenster = new JFrame("Zugtest mit zwei lokalen Clients");
                    fenster.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                    fenster.setLayout(new GridLayout(1, 2, 12, 0));
                    links.setBorder(BorderFactory.createTitledBorder("Client 1 · Bahn 1"));
                    rechts.setBorder(BorderFactory.createTitledBorder("Client 2 · Bahn 3"));
                    fenster.add(links);
                    fenster.add(rechts);
                    fenster.setSize(640, 320);
                    fenster.setLocationRelativeTo(null);
                    fenster.setVisible(true);
                });
                return;
            }
        } catch (Exception | Error fehler) {
            server.close();
            throw fehler;
        }
        server.close();
        for (TestClient c : clients) c.close();
    }

    private static void warten(BooleanSupplier bedingung) throws Exception {
        long ende = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        boolean[] fertig = new boolean[1];
        while (System.nanoTime() < ende) {
            SwingUtilities.invokeAndWait(() -> fertig[0] = bedingung.getAsBoolean());
            if (fertig[0]) return;
            Thread.sleep(10);
        }
        throw new AssertionError("Zeitüberschreitung beim Empfang des Zugstands");
    }

    private static JButton knopf(ZugPanel panel, int index) {
        return (JButton) panel.getComponent(index + 2);
    }

    private static void pruefen(TestClient[] clients) throws Exception {
        ZugPanel a = clients[0].panel;
        ZugPanel b = clients[1].panel;
        // Der falsche Spieler und eine gefälschte Augenzahl dürfen nichts ändern.
        clients[1].send("ZUG|W|0");
        clients[0].send("ZUG|W|0|6");
        for (int i = 0; i < 120; i++) {
            int[] aktion = {-1, -1};
            warten(() -> {
                for (int k = 0; k < 2; k++) {
                    ZugPanel p = clients[k].panel;
                    for (int j = 0; j <= 4; j++) {
                        if (knopf(p, j).isEnabled()) {
                            aktion[0] = k;
                            aktion[1] = j;
                            return true;
                        }
                    }
                }
                return false;
            });
            if (i == 0 && (aktion[0] != 0 || aktion[1] != 0)) throw new AssertionError();
            SwingUtilities.invokeAndWait(() -> {
                ZugPanel p = clients[aktion[0]].panel;
                if (aktion[1] == 0) knopf(p, 0).doClick(0);
                else p.figurWaehlen(aktion[0] * 2, aktion[1] - 1);
            });
            if (aktion[1] > 0) {
                int bahn = aktion[0] * 2;
                int figur = aktion[1] - 1;
                warten(() -> a.getFeld(bahn, figur) == bahn * 10
                        && b.getFeld(bahn, figur) == bahn * 10);
                System.out.println("OK: Beide Clients sehen die herausgesetzte Figur auf demselben Feld.");
                return;
            }
        }
        throw new AssertionError("Keine Figur herausgesetzt");
    }
}