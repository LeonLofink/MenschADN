package my_project.model;

import KAGO_framework.model.abitur.netz.Client;

import java.net.Socket;

public class Client1 extends Client {
 public  Client1(String pServerIP, int pServerPort) {
     super(pServerIP, pServerPort);
 }
    @Override
    public void processMessage(String pMessage) {

    }
}
