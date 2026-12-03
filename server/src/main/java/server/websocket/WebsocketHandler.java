package server.websocket;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import dataaccess.sql.AuthDacSql;
import dataaccess.sql.GameDacSql;
import io.javalin.websocket.*;
import model.AuthData;
import model.GameData;
import model.JoinRequestData;
import org.jetbrains.annotations.NotNull;
import websocket.commands.MakeMoveCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;
import java.io.IOException;
import java.util.HashMap;
import java.util.concurrent.TimeUnit;

public class WebsocketHandler implements WsConnectHandler, WsCloseHandler, WsMessageHandler {

    public HashMap<String, ConnectionInstance> connections = new HashMap();
    public GameDacSql gameDac;
    public AuthDacSql authDac;

    // todo: temp
    public ConnectionInstance tempConnection;

    public WebsocketHandler() {
        authDac = new AuthDacSql();
        gameDac = new GameDacSql();
    }

    @Override
    public void handleClose(@NotNull WsCloseContext context) throws Exception {
        System.out.println("connection closed");
    }
    @Override
    public void handleConnect(WsConnectContext context) throws Exception {
        context.enableAutomaticPings(30, TimeUnit.SECONDS);
//        String username = authDac.getUsername(context.)
//        connections.put(context.sessionId(), new ConnectionInstance(context.session));
    }

    @Override
    public void handleMessage(WsMessageContext context) throws Exception {
        // this is where the different parsing goes
        var connection = new ConnectionInstance(context.session);
        var requestBody = new Gson().fromJson(context.message(), MakeMoveCommand.class);
        var commandType = requestBody.getCommandType();

        switch (commandType){
            case CONNECT -> connectHandler(requestBody, connection);
            case LEAVE -> leaveHandler(requestBody);
            case RESIGN -> resignHandler(requestBody);
            case MAKE_MOVE -> moveHandler(requestBody, connection);
        }
    }

    // ---------- Helpers ----------
    private void connectHandler(MakeMoveCommand command, ConnectionInstance connection) throws IOException {
        //pull game from dao
        GameData game = gameDac.getGame(command.getGameID());
        LoadGameMessage board = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, game);
        String message = new Gson().toJson(board);
        connection.send(message);

        //send back to client

        //notify all other connections
    }
    private void leaveHandler(MakeMoveCommand requestBody) {
        String color = requestBody.getTeamColor()== ChessGame.TeamColor.WHITE ? "WHITE" : "BLACK";
        JoinRequestData request = new JoinRequestData(requestBody.getGameID(), color, null);
        try {
            gameDac.leaveGame(request);
        } catch (Exception e) {
            System.out.print("Server error");
        }
    }
    private void resignHandler(MakeMoveCommand requestBody) {
    }
    private void moveHandler(MakeMoveCommand command, ConnectionInstance connection) throws IOException {

        GameData metaData = gameDac.getGame(command.getGameID());
        ChessGame game = metaData.game();
        ChessMove requestedMove = command.move;

        try {
            game.makeMove(requestedMove);
            GameData updatedGame = new GameData(metaData.gameID(), metaData.whiteUsername(),
                    metaData.blackUsername(), metaData.gameName(), game, metaData.status());
            gameDac.updateGame(updatedGame);
            LoadGameMessage board = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, metaData);
            String message = new Gson().toJson(board);
            connection.send(message);
        } catch (InvalidMoveException e) {
            String msg = "Move not made.";
            ErrorMessage err = new ErrorMessage(ServerMessage.ServerMessageType.NOTIFICATION, msg, ErrorMessage.ERR_TYPE.USER_BAD_DATA);
            String message = new Gson().toJson(err);
            connection.send(message);
        }
    }
}
