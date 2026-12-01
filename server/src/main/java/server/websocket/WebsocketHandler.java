package server.websocket;

import com.google.gson.Gson;
import dataaccess.sql.AuthDacSql;
import dataaccess.sql.GameDacSql;
import io.javalin.websocket.*;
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
        connections.put(context.sessionId(), new ConnectionInstance());
    }

    @Override
    public void handleMessage(WsMessageContext context) throws Exception {
        // this is where the different parsing goes
        var requestBody = new Gson().fromJson(context.message(), MakeMoveCommand.class);
        var commandType = requestBody.getCommandType();

        switch (commandType){
            case CONNECT -> connectHandler(requestBody, context.sessionId());
            case LEAVE -> leaveHandler(requestBody);
            case RESIGN -> resignHandler(requestBody);
            case MAKE_MOVE -> moveHandler(requestBody);
        }
    }

    // ---------- Helpers ----------
    private void connectHandler(MakeMoveCommand command, String sessionID) throws IOException {
        //pull game from dao
        GameData game = gameDac.getGame(command.getGameID());
        Connection connection = connections.get(sessionID);
        LoadGameMessage board = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, game);
        connection.send(new Gson().toJson(board));


        //send back to client

        //notify all other connections
    }
    private void leaveHandler(MakeMoveCommand requestBody) {
    }
    private void resignHandler(MakeMoveCommand requestBody) {
    }
    private void moveHandler(MakeMoveCommand requestBody) {
    }
}
