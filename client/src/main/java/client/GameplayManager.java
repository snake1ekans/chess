package client;

import jakarta.websocket.*;
import java.net.URI;
import java.util.Objects;
import java.util.Scanner;

public class GameplayManager extends Endpoint {

    public Session session;

    public GameplayManager() throws Exception {
        URI uri = new URI("ws://localhost:8080/ws");
        WebSocketContainer wsCtr = ContainerProvider.getWebSocketContainer();
        this.session = wsCtr.connectToServer(this, uri);

        this.session.addMessageHandler(new MessageHandler.Whole<String>() {
            public void onMessage(String msg) {
                switch (msg) {
                    case ("NOTIFICATION"):
                        notifHelper();
                        break;
                    case ("ERROR"):
                        errorHelper();
                        break;
                    case ("LOAD_GAME"):
                        loadHelper();
                        break;
                }

            }
        });
    };

    public void onOpen(Session session, EndpointConfig endpointConfig) {

    }

    //----- Message Helpers -----
    private void notifHelper() {

    }

    private void errorHelper() {

    }
    private void loadHelper() {

    }




}
