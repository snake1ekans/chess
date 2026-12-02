package server.websocket;

import chess.ChessBoard;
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
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.HashMap;
import java.util.concurrent.TimeUnit;

public class WebsocketHandler implements WsConnectHandler, WsCloseHandler, WsMessageHandler {

    public HashMap<String, ConnectionInstance> connections = new HashMap();
    public GameDacSql gameDac;
    public AuthDacSql authDac;

    public ConnectionInstance tempConnection;


    public WebsocketHandler() {
        authDac = new AuthDacSql();
        gameDac = new GameDacSql();
    }

    @Override
    public void handleClose(WsCloseContext context) throws Exception {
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
//            case LEAVE -> leaveHandler(requestBody);
            case RESIGN -> resignHandler(requestBody);
            case MAKE_MOVE -> moveHandler(requestBody);
        }
    }

    // ---------- Helpers ----------
    private void connectHandler(MakeMoveCommand command, ConnectionInstance connection) throws IOException {
        //pull game from dao
        tempConnection = connection;
        GameData game = gameDac.getGame(command.getGameID());

//        Connection connection = connections.get(sessionID);
        LoadGameMessage board = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, game);
        String message = new Gson().toJson(board);
        connection.send(message);


        //send back to client

        //notify all other connections
    }
    private void leaveHandler(MakeMoveCommand requestBody, AuthData token) {
        AuthData userName = authDac.getUsername(token); //get the authtoken
        GameData game = gameDac.joinGame(new JoinRequestData(requestBody.getGameID(), playerColor, userName));
    }
    private void resignHandler(MakeMoveCommand requestBody) {
    }
    private void moveHandler(MakeMoveCommand command) {

        GameData metaData = gameDac.getGame(command.getGameID());
        ChessGame game = metaData.game();
        ChessMove requestedMove = command.move;

        // todo: write logic to catch
        try {
            game.makeMove(requestedMove);
        } catch (InvalidMoveException e) {
            //make a new statement with an error and don't update when trying to move a piece that's not your color
        }

    }
}
