package my_project.model;

import KAGO_framework.model.abitur.netz.Client;

import java.net.Socket;

public class Client1 extends Client {
    int playerNumber;
 public  Client1(String pServerIP, int pServerPort) {
     super(pServerIP, pServerPort);
 }
    @Override
    public void processMessage(String pMessage) {
        my_project.view.ZugPanel panel = zugPanel;
        if (panel != null && panel.empfangen(pMessage)) return;
    }

    public void setPlayerNumber(int pPlayerNumber) {
        playerNumber = pPlayerNumber;
    }

    private volatile my_project.view.ZugPanel zugPanel;

    public my_project.view.ZugPanel getZugPanel() {
        if (zugPanel == null) {
            zugPanel = new my_project.view.ZugPanel(this::send);
            zugPanel.standAnfordern();
        }
        return zugPanel;
    }

}
