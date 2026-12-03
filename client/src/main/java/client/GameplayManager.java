package client;

import chess.ChessGame;
import chess.ChessMove;
import com.google.gson.Gson;
import jakarta.websocket.*;
import model.AuthData;
import model.GameData;
import ui.Renderer;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;
import java.io.IOException;
import java.net.URI;
import java.util.Objects;

public class GameplayManager extends Endpoint {

    private final Session session;
    private final Integer gameID;
    private final AuthData auth;
    public ChessGame.TeamColor boardColor;
    public GameData activeGame;
    public Renderer renderer;

    public GameplayManager(Integer port, Integer gameID, AuthData auth, Renderer renderer, String color) throws Exception {
        this.gameID = gameID;
        this.auth = auth;
        this.boardColor = (Objects.equals(color, "BLACK"))? ChessGame.TeamColor.BLACK : ChessGame.TeamColor.WHITE;
        this.renderer = renderer;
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
                        renderer.renderBoard(activeGame.game(), null, boardColor);
                        break;
                    case NOTIFICATION:
                        var notification = deserializer.fromJson(msg, NotificationMessage.class);
                        notifHandler(notification);
                    case ERROR:
                        var err = deserializer.fromJson(msg, ErrorMessage.class);
                        errorHandler(err);
                }
            }
        });
        connect(gameID);
    }
    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {}



    //----- Message Handlers -----
    private void notifHandler(NotificationMessage msg) {
        System.out.println(msg.message);
    }

    private void errorHandler(ErrorMessage errorMessage) {
        if (errorMessage.errType== ErrorMessage.ERR_TYPE.USER_BAD_DATA){
            // move out of turn
            if (activeGame.game().getTeamTurn() != boardColor){
                String userString = errorMessage.errorMessage +
                        " Please wait until your opponent has moved and try again.";
                System.out.println(userString);
            } else {
                String userString = errorMessage.errorMessage +
                        " Please make another move.";
                System.out.println(userString);
            }
        } else if (errorMessage.errType == ErrorMessage.ERR_TYPE.USER_BAD_ID) {
            String text = errorMessage.errorMessage +
                    " Please verify the ID and try again.";
            System.out.println(text);
        }
    }

    private GameData loadHandler(GameData game) {
        return game;
    }

    // ------- Helpers from ServerFacade ---------
    private void connect(Integer gameID) throws IOException {
        var connectMessage = new UserGameCommand(
                UserGameCommand.CommandType.CONNECT, auth.authToken(), gameID, boardColor, auth.username()
        );
        this.session.getBasicRemote().sendText(new Gson().toJson(connectMessage));
    }
    public boolean leave() throws IOException {
        var leaveMessage = new UserGameCommand(
                UserGameCommand.CommandType.LEAVE, auth.authToken(), gameID, boardColor, auth.username());
        this.session.getBasicRemote().sendText(new Gson().toJson(leaveMessage));
        return true;
    }
    public void move(ChessMove move) throws IOException {
        var moveMessage = new MakeMoveCommand(
                UserGameCommand.CommandType.MAKE_MOVE, auth.authToken(), gameID, boardColor, move, auth.username());
        this.session.getBasicRemote().sendText(new Gson().toJson(moveMessage));

    }
    public void redraw() {
        renderer.renderBoard(activeGame.game(), null, boardColor);
    }
    public void highlight(String piece){
        renderer.renderBoard(activeGame.game(), piece, boardColor);
    }
    public void resign() throws IOException {
        var resignMessage = new UserGameCommand(
                UserGameCommand.CommandType.RESIGN, auth.authToken(), gameID, boardColor, auth.username());
        this.session.getBasicRemote().sendText(new Gson().toJson(resignMessage));
    }
}
