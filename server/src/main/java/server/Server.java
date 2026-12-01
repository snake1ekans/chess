package server;

import com.google.gson.Gson;
import exceptions.*;
import io.javalin.*;
import io.javalin.http.Context;
import io.javalin.websocket.WsConfig;
import model.AuthData;
import model.GameData;
import model.UserData;
import server.websocket.WebsocketHandler;
import service.AuthService;
import service.GameService;
import model.JoinRequestData;
import service.UserService;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class Server {

    private final Javalin javalin; //server obj
    private final AuthService authService; // AuthService object
    private final GameService gameService; // AuthService object
    private final UserService userService;
    private final WebsocketHandler websocketHandler = new WebsocketHandler();


    // ------- Publics ---------

    public Server() {
        javalin = Javalin.create(config -> config.staticFiles.add("web"));
        // endpoints
        javalin.post("/user", this::registerHandler);
        javalin.post("/session", this::loginHandler);
        javalin.delete("/session", this::logoutHandler);
        javalin.get("/game", this::listHandler);
        javalin.post("/game", this::createHandler);
        javalin.put("/game", this::joinHandler);
        javalin.delete("/db", this::clearHandler);
        javalin.ws("/ws", this::gameplayHandler);
        try {
            authService = new AuthService();
            gameService = new GameService();
            userService = new UserService();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    public int run(int desiredPort) {
        javalin.start(desiredPort);
        return javalin.port();
    }
    public void stop() {
        javalin.stop();
    }

    // ---------- Handlers ----------

    private void registerHandler(Context context){
        UserData requestData = new Gson().fromJson(context.body(), UserData.class);
        try {
            userService.register(requestData);
            AuthData token = authService.login(requestData);
            context.contentType("application/json");
            context.status(200);
            context.result(new Gson().toJson(Map.of("username", requestData.username(), "authToken", token.authToken())));
        } catch (DataConflictException user_exists) {
            context.contentType("application/json");
            context.status(403);
            context.result(new Gson().toJson(Map.of("message", "error: already taken")));
        } catch (IncompleteRequestException missing_data) {
            badRequestHelper(context);
        } catch (DatabaseException n ) {
            serverErrorHelper(context);
        }
    }
    private void loginHandler(Context context) throws DataConflictException {
        UserData requestData = new Gson().fromJson(context.body(), UserData.class);
        try {
            userService.login(requestData);
            AuthData token = authService.login(requestData);
            context.contentType("application/json");
            context.status(200);
            context.result(new Gson().toJson(Map.of("username", requestData.username(), "authToken", token.authToken())));
        } catch (IncompleteRequestException missingData) {
            badRequestHelper(context);
        } catch (DataConflictException | DataAccessException badData) {
            unauthorizedHelper(context);
        } catch (DatabaseException n ) {
            serverErrorHelper(context);
        }
    }
    private void logoutHandler(Context context){
        AuthData authData = new AuthData(null, context.header("authorization"));
        try {
            authService.authorize(authData);
            authService.logout(authData);
            context.status(200);
        } catch (NotAuthorizedException | IncompleteRequestException n) {
            unauthorizedHelper(context);
        } catch (DatabaseException n ) {
            serverErrorHelper(context);
        }
    }
    private void createHandler(Context context){
        try {
            GameData requestData = new Gson().fromJson(context.body(), GameData.class);
            authService.authorize(new AuthData(null, context.header("authorization")));
            Integer gameID = gameService.createGame(requestData);

            context.status(200);
            context.result(new Gson().toJson(Map.of("gameID", gameID)));
        } catch (NotAuthorizedException n) {
            unauthorizedHelper(context);
        } catch (IncompleteRequestException missingData) {
            badRequestHelper(context);
        } catch (DatabaseException n ) {
            serverErrorHelper(context);
        }
    }
    private void joinHandler(Context context) throws NotAuthorizedException {
        try {
            JoinRequestData requestData = new Gson().fromJson(context.body(), JoinRequestData.class);
            AuthData authToken = new AuthData(null, context.header("authorization"));
            authService.authorize(authToken);
            gameService.joinGame(new JoinRequestData(requestData.gameID(),
                    requestData.playerColor(), authService.getUsername(authToken)));
            context.status(200);
        } catch (NotAuthorizedException n) {
            unauthorizedHelper(context);
        } catch (IncompleteRequestException | DataAccessException n) {
            badRequestHelper(context);
        } catch (DataConflictException n) {
            context.status(403);
            context.result(new Gson().toJson(Map.of("message", "error: already taken")));
        } catch (DatabaseException n){
            serverErrorHelper(context);
        }
    }
    private void listHandler(Context context){
        try {
            authService.authorize(new AuthData(null, context.header("authorization")));
            List<GameData> gameHashMap = gameService.getGames();
            context.contentType("application/json");
            context.result(new Gson().toJson(Map.of("games", gameHashMap)));
            context.status(200);
        } catch (NotAuthorizedException n) {
            unauthorizedHelper(context);
        } catch (IncompleteRequestException missingData) {
            badRequestHelper(context);
        } catch (DatabaseException n ) {
            serverErrorHelper(context);
        }
    }
    private void gameplayHandler(WsConfig wsConfig) {
        wsConfig.onConnect(websocketHandler);
        wsConfig.onMessage(websocketHandler);
        wsConfig.onClose(websocketHandler);
    }
    private void clearHandler(Context context){
        try {
            authService.deleteDB();
            userService.deleteDB();
            gameService.deleteDB();
        } catch (DatabaseException n) {
            serverErrorHelper(context);
        }
    }

    // ---------- Helpers ----------

    private void badRequestHelper(Context context) {
        context.contentType("application/json");
        context.status(400);
        context.result(new Gson().toJson(Map.of("message", "error: bad request")));
    }
    private void unauthorizedHelper(Context context) {
        context.contentType("application/json");
        context.status(401);
        context.result(new Gson().toJson(Map.of("message", "error: unauthorized")));
    }
    private void serverErrorHelper(Context context) {
        context.contentType("application/json");
        context.status(500);
        context.result(new Gson().toJson(Map.of("message", "Internal Server Error. Please reload or check your connection.")));

    }
}