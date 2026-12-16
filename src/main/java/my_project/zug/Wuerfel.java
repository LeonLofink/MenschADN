package my_project.zug;

import java.util.Random;

public  class Wuerfel {
    private final Random zufall = new Random();

    public int wuerfeln() {
        return zufall.nextInt(6) + 1;
    }
}