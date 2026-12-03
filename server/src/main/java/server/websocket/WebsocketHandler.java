package server.websocket;

import chess.*;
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
    public AuthDacSql authDac;

    public WebsocketHandler() {
        gameDac = new GameDacSql();
        authDac = new AuthDacSql();
    }
    @Override
    public void handleClose(@NotNull WsCloseContext context) throws Exception {
        System.out.println("connection closed");
    }
    @Override
    public void handleConnect(WsConnectContext context) throws Exception {
        context.enableAutomaticPings(5, TimeUnit.SECONDS);
    }
    @Override
    public void handleMessage(WsMessageContext context) throws Exception {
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

        if (verifyAuth(command, connection)){return;}

        GameData game = gameDac.getGame(command.getGameID());
        if (game == null){
            badId(connection);
            return;
        }

        LoadGameMessage board = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, game);
        String message = new Gson().toJson(board);
        connection.send(message);

        if (connections.get(game.gameID()) == null){
            HashMap<String, ConnectionInstance> hashedConnection = new HashMap<>();
            hashedConnection.put(command.getAuthToken(), connection);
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
            broadcast(game.gameID(), notif, null);
            HashMap<String, ConnectionInstance> instances = connections.get(game.gameID());
            instances.put(command.getAuthToken(), connection);
            connections.put(game.gameID(), instances);
        }
    }
    private void leaveHandler(MakeMoveCommand command, ConnectionInstance connection) throws DataAccessException, IOException {
        String color = command.getTeamColor()== ChessGame.TeamColor.WHITE ? "BLACK" : "WHITE";
        JoinRequestData request = new JoinRequestData(command.getGameID(), color, null);
        gameDac.leaveGame(request);

        HashMap<String, ConnectionInstance> instances = connections.get(command.getGameID());
        instances.remove(command.getAuthToken());
        connections.put(command.getGameID(), instances);

        String username = authDac.getUsername(new AuthData(null,command.getAuthToken()));
        String notif = username + " has left the game.";
        broadcast(command.getGameID(), notif, null);

    }
    private void resignHandler(MakeMoveCommand command, ConnectionInstance connection) throws IOException {

        GameData game = gameDac.getGame(command.getGameID());
        if (game == null) {
            badId(connection);
            return;
        }
        // observer check
        String requestUser = authDac.getUsername(new AuthData(null, command.getAuthToken()));
        if (!Objects.equals(requestUser, game.blackUsername()) && !Objects.equals(requestUser, game.whiteUsername())){
            String msg = "Observers cannot make moves.";
            ErrorMessage err = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, msg, ErrorMessage.ErrType.USER_BAD_DATA);
            String message = new Gson().toJson(err);
            connection.send(message);
            return;
        }

        if (game.status() != GameData.Status.ACTIVE){
            String msg = "Game has been completed. No more moves can be made.";
            ErrorMessage err = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, msg, ErrorMessage.ErrType.USER_BAD_DATA);
            String message = new Gson().toJson(err);
            connection.send(message);
            return;
        }
        GameData.Status status = (command.getTeamColor() == ChessGame.TeamColor.BLACK) ? GameData.Status.VIC_W : GameData.Status.VIC_B;
        GameData resigned = new GameData(game.gameID(), game.whiteUsername(), game.blackUsername(), game.gameName(), game.game(), status);
        gameDac.updateGame(resigned);

        broadcast(game.gameID(), command.getUsername() + " has resigned.", null);
    }
    private void moveHandler(MakeMoveCommand command, ConnectionInstance connection) throws IOException {

        if (verifyAuth(command, connection)){return;}
        String requestUser = authDac.getUsername(new AuthData(null, command.getAuthToken()));
        GameData metaData = gameDac.getGame(command.getGameID());
        ChessGame game = metaData.game();
        ChessMove requestedMove = command.move;
        // game completion check
        if (metaData.status() != GameData.Status.ACTIVE){
            badId(connection);
            return;
        }

        // observer check
        if (!Objects.equals(requestUser, metaData.blackUsername()) && !Objects.equals(requestUser, metaData.whiteUsername())){
            String msg = "Observers cannot make moves.";
            ErrorMessage err = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, msg, ErrorMessage.ErrType.USER_BAD_DATA);
            String message = new Gson().toJson(err);
            connection.send(message);
            return;
        }
        // Check for right piece
        ChessPiece movePiece = game.getBoard().getPiece(requestedMove.getStartPosition());
        ChessGame.TeamColor playerColor = null;
        if (Objects.equals(requestUser, metaData.blackUsername())){
            playerColor = ChessGame.TeamColor.BLACK;
        }
        if (Objects.equals(requestUser, metaData.whiteUsername())){
            playerColor = ChessGame.TeamColor.WHITE;
        }

        if (movePiece.getTeamColor() != playerColor){
            String msg = "Move not made.";
            ErrorMessage err = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, msg, ErrorMessage.ErrType.USER_BAD_DATA);
            String message = new Gson().toJson(err);
            connection.send(message);
            return;
        }
        try {
            game.makeMove(requestedMove);
            GameData updatedGame = new GameData(metaData.gameID(), metaData.whiteUsername(),
                    metaData.blackUsername(), metaData.gameName(), game, metaData.status());
            gameDac.updateGame(updatedGame);
            updateMove(metaData.gameID(), metaData);
            String message = moveParser(command);
            broadcast(metaData.gameID(), message, command.getAuthToken());
            checkNotifier(metaData);
        } catch (InvalidMoveException e) {
            String msg = "Move not made.";
            ErrorMessage err = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, msg, ErrorMessage.ErrType.USER_BAD_DATA);
            String message = new Gson().toJson(err);
            connection.send(message);
        }
    }

    // ---------- Helpers ----------
    private void broadcast(Integer gameID, String notif, String exclude) throws IOException {

        NotificationMessage notificationMessage = new NotificationMessage(
                ServerMessage.ServerMessageType.NOTIFICATION, notif);
        String serialized = new Gson().toJson(notificationMessage);
        var userSet = connections.get(gameID).entrySet();

        for (Map.Entry<String, ConnectionInstance> e : userSet){
            if (Objects.equals(e.getKey(), exclude)){
                continue;
            }
            Connection conn = e.getValue();
            conn.send(serialized);
        }
    }
    private Boolean verifyAuth(MakeMoveCommand command, ConnectionInstance connection) throws IOException {
        if (!authDac.checkToken(new AuthData(null, command.getAuthToken()))){
            String errorText = "Unauthorized request. Please log out and log in to try again.";
            ErrorMessage error = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, errorText, ErrorMessage.ErrType.USER_BAD_AUTH);
            String message = new Gson().toJson(error);
            connection.send(message);
            return true;
        }
        return false;
    }
    private void updateMove(Integer gameID, GameData game) throws IOException {
        LoadGameMessage board = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, game);
        String message = new Gson().toJson(board);
        var userSet = connections.get(gameID).entrySet();
        for (Map.Entry<String, ConnectionInstance> e : userSet){
            Connection conn = e.getValue();
            conn.send(message);
        }
    }
    private void checkNotifier(GameData gameEntry) throws IOException {
        ChessGame game = gameEntry.game();
        if (game.isInCheckmate(ChessGame.TeamColor.BLACK)) {
            broadcast(gameEntry.gameID(), "Checkmate! " + gameEntry.blackUsername() + " (Black) has lost.", null);
            GameData resigned = new GameData(gameEntry.gameID(), gameEntry.whiteUsername(),
                    gameEntry.blackUsername(), gameEntry.gameName(), gameEntry.game(), GameData.Status.VIC_W);
            gameDac.updateGame(resigned);
        } else if (game.isInCheckmate(ChessGame.TeamColor.WHITE)) {
            broadcast(gameEntry.gameID(), "Checkmate! " + gameEntry.whiteUsername() + " (White) has lost.", null);
            GameData resigned = new GameData(gameEntry.gameID(), gameEntry.whiteUsername(),
                    gameEntry.blackUsername(), gameEntry.gameName(), gameEntry.game(), GameData.Status.VIC_B);
            gameDac.updateGame(resigned);
        } else if (game.isInStalemate(ChessGame.TeamColor.WHITE)) {
            broadcast(gameEntry.gameID(), "Stalemate! " + gameEntry.whiteUsername() + " and " + gameEntry.blackUsername() + "draw.", null);
            GameData resigned = new GameData(gameEntry.gameID(), gameEntry.whiteUsername(),
                    gameEntry.blackUsername(), gameEntry.gameName(), gameEntry.game(), GameData.Status.STALE);
            gameDac.updateGame(resigned);
        } else if (game.isInCheck(ChessGame.TeamColor.BLACK)) {
            broadcast(gameEntry.gameID(), gameEntry.blackUsername() + " (Black) is in check.", null);
        } else if (game.isInCheck(ChessGame.TeamColor.WHITE)) {
            broadcast(gameEntry.gameID(), gameEntry.whiteUsername() + " (White) is in check.", null);
        }
    }
    private String moveParser(MakeMoveCommand command){
        ChessMove move = command.move;
        Map<Integer, String> letters = Map.of(1,"a",2,"b",3,"c",4,"d",5,"e",6,"f",7,"g",8,"h");
        String start = letters.get(move.getStartPosition().getColumn()) + move.getStartPosition().getRow();
        String end = letters.get(move.getEndPosition().getColumn()) + move.getEndPosition().getRow();
        return command.getUsername() + " moved from " + start + " to " + end;
    }
    private void badId (ConnectionInstance connection) throws IOException {
        String errorText = "Invalid Game Id.";
        ErrorMessage error = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, errorText, ErrorMessage.ErrType.USER_BAD_ID);
        String message = new Gson().toJson(error);
        connection.send(message);
    }
}
