package my_project.model;

public class Spieler {
    String ip;
    int port;
    private String farbeHex;

    public String getFarbeHex() { return farbeHex; }
    public void setFarbeHex(String farbeHex) { this.farbeHex = farbeHex; }
    public Spieler(String ip, int port) {
        this.ip = ip;
        this.port = port;
    }

    public String getIP(){
        return ip;
    }

    public boolean isPlayer(String pIP, int port){
        return ip.equals(pIP) && port == this.port;
    }
}
