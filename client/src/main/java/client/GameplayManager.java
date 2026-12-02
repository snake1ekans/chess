package client;

import chess.ChessGame;
import com.google.gson.Gson;
import jakarta.websocket.*;
import model.AuthData;
import model.GameData;
import websocket.commands.UserGameCommand;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;
import java.io.IOException;
import java.net.URI;

public class GameplayManager extends Endpoint {

    private final Session session;
    private final Integer gameID;
    private final AuthData auth;
    public GameData activeGame;

    public GameplayManager(Integer port, Integer gameID, AuthData auth) throws Exception {
        this.gameID = gameID;
        this.auth = auth;
        String wsString = "ws://localhost:" + port + "/ws";
        URI uri = new URI(wsString);
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        this.session = container.connectToServer(this, uri);

        this.session.addMessageHandler(new MessageHandler.Whole<String>() {
            @Override
            public void onMessage(String msg) {
                Gson deserializer = new Gson();
                ServerMessage requestInit = deserializer.fromJson(msg, ServerMessage.class);
                switch (requestInit.getServerMessageType()){
                    case LOAD_GAME:
                        var loadRequest = deserializer.fromJson(msg, LoadGameMessage.class);
                        GameData game = loadRequest.getGame();
                        activeGame = loadHandler(game);
                        break;
                    case NOTIFICATION:
                        var notification = deserializer.fromJson(msg, NotificationMessage.class);
                    case ERROR:

                }
            }
        });
        connect(gameID);
    }
    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {}



    //----- Message Handlers -----
    private void notifHandler() {

    }

    private void errorHandler() {

    }
    private GameData loadHandler(GameData game) {
        return game;
    }

    // ------- Helpers from ServerFacade ---------
    private void connect(Integer gameID) throws IOException {
        var connectMessage = new UserGameCommand(UserGameCommand.CommandType.CONNECT, auth.authToken(), gameID);
        this.session.getBasicRemote().sendText(new Gson().toJson(connectMessage));
    }

    public ChessGame redraw(){
        return new ChessGame();
    }
}
