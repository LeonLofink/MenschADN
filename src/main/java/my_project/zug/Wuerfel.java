package my_project.zug;

import java.util.Random;

public class Wuerfel {
    private final Random zufall = new Random();

    public int wuerfeln() {
        // nextInt(6) liefert 0 bis 5. Wir benötigen 1 bis 6.
        return zufall.nextInt(6) + 1;
    }
}