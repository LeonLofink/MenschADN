package my_project.zug;

import java.util.function.IntSupplier;

/** Ein Exemplar pro Partie auf dem Server. Bahnen und Figuren werden ab 0 gezählt. */
public final class ZugLogik {
    private final FeldGraph graph = new FeldGraph();
    private final int[][] feld = new int[4][4];
    private final boolean[] besetzt;
    private final IntSupplier wuerfel;
    private int amZug;
    private int letzterWurf;
    private int versuch;
    private boolean auswahlOffen;

    public ZugLogik(boolean[] bahnen, int ersteBahn) {
        this(bahnen, ersteBahn, new Wuerfel()::wuerfeln);
    }

    // Im Test kann man gezielt eine bestimmte Würfelfolge vorgeben.
    ZugLogik(boolean[] bahnen, int ersteBahn, IntSupplier wuerfel) {
        if (bahnen.length != 4 || ersteBahn < 0 || ersteBahn > 3 || !bahnen[ersteBahn]) {
            throw new IllegalArgumentException("Ungültige Bahnbelegung");
        }
        besetzt = bahnen.clone();
        amZug = ersteBahn;
        this.wuerfel = wuerfel;
        for (int b = 0; b < 4; b++) {
            for (int f = 0; f < 4; f++) {
                feld[b][f] = FeldGraph.haus(b, f);
            }
        }
    }

    public int getAmZug() { return amZug; }
    public int getLetzterWurf() { return letzterWurf; }
    public int getVersuch() { return versuch; }
    public int getFeld(int bahn, int figur) { return feld[bahn][figur]; }
    public boolean istBesetzt(int bahn) { return besetzt[bahn]; }
    public boolean darfWuerfeln(int bahn) { return bahn == amZug && !auswahlOffen; }

    /** Ein Fehlschlag verbraucht keinen Wurf und verändert keine Position. */
    public boolean wuerfeln(int bahn) {
        if (!darfWuerfeln(bahn)) return false;
        letzterWurf = wuerfel.getAsInt();
        versuch++;
        auswahlOffen = true;
        for (int f = 0; f < 4; f++) {
            if (darfZiehen(bahn, f)) return true;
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
        if (!auswahlOffen || bahn != amZug || figur < 0 || figur >= 4) return false;
        int von = feld[bahn][figur];
        int start = FeldGraph.start(bahn);
        if (hatFigurImHaus()) {
            int aufStart = eigeneFigur(start);
            // Bei einer Sechs geht das Heraussetzen vor, falls das Startfeld frei
            // oder von einer gegnerischen Figur besetzt ist.
            if (letzterWurf == 6 && aufStart == -1) return von >= 56;
            // Die eigene Startfigur muss Platz machen, falls sie ziehen kann.
            if (aufStart != -1 && zielfeld(aufStart, letzterWurf) != -1) {
                return figur == aufStart;
            }
        }
        return zielfeld(figur, letzterWurf) != -1;
    }

    public boolean bewegen(int bahn, int figur) {
        if (!darfZiehen(bahn, figur)) return false;
        int nach = zielfeld(figur, letzterWurf);
        if (nach < 40) {
            for (int b = 0; b < 4; b++) {
                if (b == bahn || !besetzt[b]) continue;
                for (int f = 0; f < 4; f++) {
                    if (feld[b][f] == nach) feld[b][f] = FeldGraph.haus(b, f);
                }
            }
        }
        feld[bahn][figur] = nach;
        auswahlOffen = false;
        versuch = 0;
        if (letzterWurf != 6) naechsteBahn();
        return true;
    }

    private int zielfeld(int figur, int augen) {
        int position = feld[amZug][figur];
        if (position >= 56) {
            if (augen != 6) return -1;
            augen = 1; // Beim Heraussetzen landet die Figur direkt auf A.
        }
        for (int schritt = 1; schritt <= augen; schritt++) {
            position = graph.weiter(position, amZug);
            if (position < 0) return -1;
            // Auf der Laufbahn darf man überspringen, in der Zielreihe nicht.
            if ((position >= 40 || schritt == augen) && eigeneFigur(position) != -1) {
                return -1;
            }
        }
        return position;
    }

    private int eigeneFigur(int position) {
        for (int f = 0; f < 4; f++) {
            if (feld[amZug][f] == position) return f;
        }
        return -1;
    }

    private boolean hatFigurImHaus() {
        for (int position : feld[amZug]) {
            if (position >= 56) return true;
        }
        return false;
    }

    private boolean brauchtSechs() {
        if (!hatFigurImHaus()) return false;
        for (int f = 0; f < 4; f++) {
            if (feld[amZug][f] < 40 || zielfeld(f, 1) != -1) return false;
        }
        return true;
    }

    private void naechsteBahn() {
        do {
            amZug = (amZug + 1) % 4;
        } while (!besetzt[amZug]);
        versuch = 0;
    }
}