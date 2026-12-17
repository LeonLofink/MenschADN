package my_project.model;

/**
 * Speichert die IP-Adresse, den Verbindungsport und die bestätigte Farbe eines
 * Netzwerkteilnehmers. Zwei Clients auf demselben Rechner können dieselbe IP-Adresse haben. Der
 * Port unterscheidet ihre Verbindungen.
 */
public class Spieler {
    String ip;
    int port;
    private String farbeHex;

    /**
     * Liefert die bisher gespeicherte Spielerfarbe.
     *
     * @return HEX-Code der Farbe oder {@code null}, solange noch keine Farbe hinterlegt ist
     */
    public String getFarbeHex() { return farbeHex; }

    /**
     * Speichert den Farbcode. Format und Verfügbarkeit prüft zuvor {@link Server1}.
     *
     * @param farbeHex bestätigte Farbe im Format {@code #RRGGBB}
     */
    public void setFarbeHex(String farbeHex) { this.farbeHex = farbeHex; }

    /**
     * Legt einen Teilnehmer an, dessen Farbe anfangs noch offen ist.
     *
     * @param ip Adresse des verbundenen Clients
     * @param port vom Client verwendeter Port dieser TCP-Verbindung
     */
    public Spieler(String ip, int port) {
        this.ip = ip;
        this.port = port;
    }

    /**
     * Liefert die Adresse für Antworten an diesen Teilnehmer.
     *
     * @return IP-Adresse des Clients
     */
    public String getIP(){
        return ip;
    }

    /**
     * Vergleicht beide Merkmale der Verbindung mit den Daten des Absenders.
     *
     * @param pIP zu prüfende IP-Adresse
     * @param port zu prüfender Clientport
     * @return {@code true}, wenn IP-Adresse und Port übereinstimmen
     */
    public boolean isPlayer(String pIP, int port){
        return ip.equals(pIP) && port == this.port;
    }
}
