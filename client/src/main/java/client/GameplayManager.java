package client;

import com.google.gson.Gson;
import jakarta.websocket.*;
import model.AuthData;
import websocket.commands.UserGameCommand;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;

public class GameplayManager extends Endpoint {

    private final Session session;
    private final Integer gameID;
    private final AuthData auth;

    public GameplayManager(Integer port, Integer gameID, AuthData auth) throws Exception {
        this.gameID = gameID;
        this.auth = auth;
        String wsString = "ws://localhost:" + port + "/ws";
        URI uri = new URI(wsString);
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        this.session = container.connectToServer(this, uri);
        connect(gameID);


        this.session.addMessageHandler(new MessageHandler.Whole<String>() {
            public void onMessage(String msg) {
                var requestBody = new Gson().fromJson(msg, ServerMessage.class);
                switch (msg) {
                    case ("NOTIFICATION"):
                        notifHandler();
                        break;
                    case ("ERROR"):
                        errorHandler();
                        break;
                    case ("LOAD_GAME"):
                        loadHandler();
                        break;
                }

            }
        });
    }

    public void onOpen(Session session, EndpointConfig endpointConfig) {}

    public void connect(Integer gameID) throws IOException {
        var connectMessage = new UserGameCommand(UserGameCommand.CommandType.CONNECT, auth.authToken(), gameID);
        this.session.getBasicRemote().sendText(new Gson().toJson(connectMessage));
    }

    //----- Message Handlers -----
    private void notifHandler() {

    }

    private void errorHandler() {

    }
    private void loadHandler() {

    }






}
