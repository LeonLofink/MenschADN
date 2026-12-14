package my_project.zug;

import java.util.Random;

public final class Wuerfel {
    private final Random zufall = new Random();

    public int wuerfeln() {
        return zufall.nextInt(6) + 1;
    }
}