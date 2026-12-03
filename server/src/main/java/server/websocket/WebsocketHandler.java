package server.websocket;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import dataaccess.sql.AuthDacSql;
import dataaccess.sql.GameDacSql;
import exceptions.DataAccessException;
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
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class WebsocketHandler implements WsConnectHandler, WsCloseHandler, WsMessageHandler {

    public ConcurrentHashMap<Integer, HashMap<String, ConnectionInstance>> connections = new ConcurrentHashMap();
    public GameDacSql gameDac;

    public WebsocketHandler() {
        gameDac = new GameDacSql();
    }
    @Override
    public void handleClose(@NotNull WsCloseContext context) throws Exception {
        System.out.println("connection closed");
    }
    @Override
    public void handleConnect(WsConnectContext context) throws Exception {
        context.enableAutomaticPings(30, TimeUnit.SECONDS);
    }
    @Override
    public void handleMessage(WsMessageContext context) throws Exception {
        // this is where the different parsing goes
        var connection = new ConnectionInstance(context.session);
        var requestBody = new Gson().fromJson(context.message(), MakeMoveCommand.class);
        var commandType = requestBody.getCommandType();

        switch (commandType){
            case CONNECT -> connectHandler(requestBody, connection);
            case LEAVE -> leaveHandler(requestBody, connection);
            case RESIGN -> resignHandler(requestBody, connection);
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

        if (connections.get(game.gameID())== null){
            HashSet<ConnectionInstance> connectionsSet = new HashSet<>();
            connectionsSet.add(connection);
            HashMap<String, ConnectionInstance> hashedConnection = new HashMap<>();
            hashedConnection.put(command.getUsername(), connection);
            connections.put(game.gameID(), hashedConnection);
        } else {
            String notif;
            if (Objects.equals(game.whiteUsername(), command.getUsername())){
                notif = command.getUsername() + " is now playing for White.";
            } else if (Objects.equals(game.blackUsername(), command.getUsername())){
                notif = command.getUsername() + " is now playing for Black.";
            } else {
                notif = command.getUsername() + " is now observing.";
            }
            broadcast(game.gameID(), notif);
            HashMap<String, ConnectionInstance> instances = connections.get(game.gameID());
            instances.put(command.getUsername(), connection);
            connections.put(game.gameID(), instances);
        }

    }
    private void leaveHandler(MakeMoveCommand command, ConnectionInstance connection) throws DataAccessException, IOException {
        String color = command.getTeamColor()== ChessGame.TeamColor.WHITE ? "WHITE" : "BLACK";
        JoinRequestData request = new JoinRequestData(command.getGameID(), color, null);
        gameDac.leaveGame(request);

        HashMap<String, ConnectionInstance> instances = connections.get(command.getGameID());
        instances.remove(command.getUsername());
        connections.put(command.getGameID(), instances);

        String notif = command.getUsername() + " has left the game.";
        broadcast(command.getGameID(), notif);

    }
    private void resignHandler(MakeMoveCommand requestBody, ConnectionInstance connection) {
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

    // ---------- Helpers ----------
    private void broadcast(Integer gameID, String notif) throws IOException {
        NotificationMessage notificationMessage = new NotificationMessage(
                ServerMessage.ServerMessageType.NOTIFICATION, notif);
        String serialized = new Gson().toJson(notificationMessage);
        var userSet = connections.get(gameID).entrySet();

        for (Map.Entry<String, ConnectionInstance> e : userSet){
            Connection conn = e.getValue();
            conn.send(serialized);
        }
    }
}
