package client;

import jakarta.websocket.*;
import java.net.URI;

public class GameplayManager extends Endpoint {

    public Session session;

    public GameplayManager(Integer port, Integer GameId) throws Exception {
        String wsString = "ws://localhost:" + port + "/ws";
        URI uri = new URI(wsString);
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        this.session = container.connectToServer(this, uri);
        load(gameID);


        this.session.addMessageHandler(new MessageHandler.Whole<String>() {
            public void onMessage(String msg) {
                switch (msg) {
                    case ("NOTIFICATION"):
                        notifHandler();
                        break;
                    case ("ERROR"):
                        errorHandler();
                        break;
                    case ("LOAD_GAME"):
                        loadHandler(context);
                        break;
                }

            }
        });
    };

    public void onOpen(Session session, EndpointConfig endpointConfig) {

    }

    public void load() {

    }

    //----- Message Handlers -----
    private void notifHandler() {

    }

    private void errorHandler() {

    }
    private void loadHandler() {

    }






}
