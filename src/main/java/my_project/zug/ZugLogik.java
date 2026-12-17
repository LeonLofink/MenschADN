package my_project.zug;

import my_project.model.Wuerfel;
import my_project.view.FeldGraph;

import java.util.function.IntSupplier;

/** Hier stehen die Regeln für Würfeln, Ziehen und Spielerwechsel. */
public class ZugLogik {
    private final FeldGraph graph = new FeldGraph();
    private final int[][] feld = new int[4][4]; // feld[bahn][figur]
    private final boolean[] besetzt;
    private final IntSupplier wuerfel;
    private int amZug;
    private int letzterWurf;
    private int versuch;
    private boolean auswahlOffen;

    public ZugLogik(boolean[] bahnen, int ersteBahn) {
        this(bahnen, ersteBahn, new Wuerfel()::wuerfeln);
    }

    // Im Spiel liefert der Würfel die Zahl. Im Test kann man die Zahlen vorgeben.
    ZugLogik(boolean[] bahnen, int ersteBahn, IntSupplier wuerfel) {
        if (bahnen.length != 4 || ersteBahn < 0 || ersteBahn > 3 || !bahnen[ersteBahn]) {
            throw new IllegalArgumentException("Ungültige Bahnbelegung");
        }
        besetzt = bahnen.clone();
        amZug = ersteBahn;
        this.wuerfel = wuerfel;

        for (int bahn = 0; bahn < 4; bahn++) {
            for (int figur = 0; figur < 4; figur++) {
                feld[bahn][figur] = FeldGraph.haus(bahn, figur);
            }
        }
    }

    public boolean darfWuerfeln(int bahn) {
        return bahn == amZug && !auswahlOffen;
    }

    public boolean wuerfeln(int bahn) {
        if (!darfWuerfeln(bahn)) {
            return false;
        }
        letzterWurf = wuerfel.getAsInt();
        versuch++;
        auswahlOffen = true;

        // Sobald eine Figur ziehen kann, warten wir auf die Auswahl.
        for (int figur = 0; figur < 4; figur++) {
            if (darfZiehen(bahn, figur)) {
                return true;
            }
        }

        auswahlOffen = false;
        if (letzterWurf == 6) {
            versuch = 0;
        } else if (versuch >= 3 || !brauchtSechs()) {
            naechsteBahn();
        }
        return true;
    }

    public boolean darfZiehen(int bahn, int figur) {
        if (!auswahlOffen || bahn != amZug || figur < 0 || figur > 3) {
            return false;
        }
        if (zielfeld(figur, letzterWurf) == -1) {
            return false;
        }
        if (!hatFigurImHaus()) {
            return true;
        }

        int start = FeldGraph.start(bahn);
        // Bei einer Sechs darf eine Figur auch auf einen eigenen Stapel heraus.
        if (letzterWurf == 6) {
            if (feld[bahn][figur] >= 56) {
                return true;
            }
            // Bei freiem Start gilt weiterhin die Pflicht zum Heraussetzen.
            if (eigeneFigur(start) == -1) {
                return false;
            }
        }
        // Sind mehrere eigene Figuren am Start, darf jede davon den Start
        // freimachen. Bei einer Sechs ist alternativ Heraussetzen erlaubt.
        for (int f = 0; f < 4; f++) {
            if (feld[bahn][f] == start && zielfeld(f, letzterWurf) != -1) {
                return feld[bahn][figur] == start;
            }
        }
        return true;
    }

    public boolean bewegen(int bahn, int figur) {
        if (!darfZiehen(bahn, figur)) {
            return false;
        }
        int ziel = zielfeld(figur, letzterWurf);
        if (ziel < 40) {
            gegnerSchlagen(ziel);
        }
        feld[bahn][figur] = ziel;
        auswahlOffen = false;
        versuch = 0;
        if (letzterWurf != 6) {
            naechsteBahn();
        }
        return true;
    }

    // Berechnet das Ziel, ohne die Figur zu verschieben. -1 bedeutet blockiert.
    private int zielfeld(int figur, int schritte) {
        int position = feld[amZug][figur];
        if (position >= 56) {
            if (schritte != 6) {
                return -1;
            }
            schritte = 1; // Vom Haus führt eine Kante zum Startfeld.
        }

        for (int i = 1; i <= schritte; i++) {
            position = graph.weiter(position, amZug);
            if (position == -1) {
                return -1;
            }
            // Auf der Laufbahn dürfen eigene Figuren ein Feld teilen.
            // In der Zielreihe bleiben Zwischen- und Landefelder einzeln belegt.
            if (position >= 40 && eigeneFigur(position) != -1) {
                return -1;
            }
        }
        return position;
    }

    private void gegnerSchlagen(int ziel) {
        for (int bahn = 0; bahn < 4; bahn++) {
            if (bahn == amZug || !besetzt[bahn]) {
                continue;
            }
            for (int figur = 0; figur < 4; figur++) {
                if (feld[bahn][figur] == ziel) {
                    feld[bahn][figur] = FeldGraph.haus(bahn, figur);
                }
            }
        }
    }

    private int eigeneFigur(int position) {
        for (int figur = 0; figur < 4; figur++) {
            if (feld[amZug][figur] == position) {
                return figur;
            }
        }
        return -1;
    }

    private boolean hatFigurImHaus() {
        for (int figur = 0; figur < 4; figur++) {
            if (feld[amZug][figur] >= 56) {
                return true;
            }
        }
        return false;
    }

    // Drei Versuche gibt es nur, wenn zum Weiterspielen eine Sechs nötig ist.
    private boolean brauchtSechs() {
        if (!hatFigurImHaus()) {
            return false;
        }
        for (int figur = 0; figur < 4; figur++) {
            if (feld[amZug][figur] < 40 || zielfeld(figur, 1) != -1) {
                return false;
            }
        }
        return true;
    }

    private void naechsteBahn() {
        do {
            amZug = (amZug + 1) % 4;
        } while (!besetzt[amZug]);
        versuch = 0;
    }

    public int getAmZug() { return amZug; }
    public int getLetzterWurf() { return letzterWurf; }
    public int getVersuch() { return versuch; }
    public int getFeld(int bahn, int figur) { return feld[bahn][figur]; }
    public boolean istBesetzt(int bahn) { return besetzt[bahn]; }
}