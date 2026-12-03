package client;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import model.AuthData;
import model.GameData;
import model.UserData;
import model.JoinRequestData;
import ui.Renderer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import static java.lang.Thread.sleep;

public class ServerFacade {

    public AuthData authData;
    public final HttpClient httpClient = HttpClient.newHttpClient();
    public String boardColor;
    public Integer port;
    public static Renderer renderer = new Renderer();
    public static GameplayManager gameplayManager;
    public ChessGame activeGame;

    // functions with boolean return values can change the state of the program.
    // a True return means that the state will change to the appropriate state.

    public ServerFacade(Integer port) {
        this.port = port;
    }

    public void help(ClientMain.States userState) {
        renderer.help(userState);
    }

    // ----- http -----
    public boolean register(String[] args) throws Exception {
        if (args.length != 4){
            System.out.println("Missing information. Please reenter information and try again.");
            return false;
        }
        System.out.println("Attempting to register " + args[1] + " as a new user. Please wait.");
        UserData register = new UserData(args[1], args[2], args[3]);
        var jsonBody = new Gson().toJson(register);
        String urlstring = "http://localhost:" + port + "/user";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI(urlstring))
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .header("Content-Type", "application/json")
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 500) {
            System.out.println("Server Error. Please try again.");
            return false;
        } else if (response.statusCode() == 400) {
            System.out.println("Missing Information. Please reenter information and try again.");
            return false;
        } else if (response.statusCode()== 403) {
            System.out.println("A user with that name already exists. Please use a different username or login.");
            return false;
        } else if (response.statusCode() == 200) {
            authData = new Gson().fromJson(response.body(), AuthData.class);
            System.out.println("Registered Successfully. You are logged in. Please create or join a Game.");
            return true;
        }
        return false;
    }
    public boolean login(String[] args) throws Exception {
        if (args.length < 3){
            System.out.println("Missing Information. Please reenter information and try again.");
            return false;
        }
        System.out.println("Attempting to login " + args[1] + ". Please wait.");
        UserData register = new UserData(args[1], args[2], null);
        var jsonBody = new Gson().toJson(register);
        String urlstring = "http://localhost:" + port + "/session";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI(urlstring))
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .header("Content-Type", "application/json")
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 500) {
            System.out.println("Server Error. Please try again.");
            return false;
        } else if (response.statusCode() == 400) {
            System.out.println("Missing Information. Please reenter information and try again.");
            return false;
        } else if (response.statusCode() == 401) {
            System.out.println("Username or Password is incorrect. Please reenter information and try again.");
            return false;
        } else if (response.statusCode() == 200) {
            authData = new Gson().fromJson(response.body(), AuthData.class);
            System.out.println("Logged in Successfully. Please create or join a Game.");
            return true;
        }
        return false;
    }
    public boolean logout() throws Exception {
        System.out.println("Logging out.");
        String urlstring = "http://localhost:" + port + "/session";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI(urlstring))
                .DELETE()
                .header("Content-Type", "application/json")
                .header("Authorization", authData.authToken())
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 500) {
            System.out.println("Server Error. Please try again.");
            return false;
        } else if (response.statusCode() == 401) {
            System.out.println("Missing information. Please try again.");
            return false;
        } else if (response.statusCode() == 200) {
            authData = null;
            System.out.println("Logged out Successfully. You may log in or quit the program.");
            return true;
        }
        return false;
    }
    public boolean create(String[] args) throws Exception {
        if (authCheck()){
            System.out.println("Authorization error. Please restart your client.");
            return false;
        }
        if (args.length < 2){
            System.out.println("Please name your game");
            return false;
        }
        System.out.println("Creating Game.");
        GameData game = new GameData(null, null, null, args[1], null, null);
        var jsonBody = new Gson().toJson(game);
        String urlstring = "http://localhost:" + port + "/game";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI(urlstring))
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .header("Content-Type", "application/json")
                .header("Authorization", authData.authToken())
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 500) {
            System.out.println("Server Error. Please try again.");
            return false;
        } else if (response.statusCode() == 400) {
            System.out.println("Missing Information. Please reenter information and try again.");
            return false;
        } else if (response.statusCode() == 401) {
            System.out.println("Missing Authorization. Please log out, log back in, and try again.");
            return false;
        } else if (response.statusCode() == 200) {
            var gameId = new Gson().fromJson(response.body(), Map.class);
            System.out.printf("Game '%s' created with ID : %.0f. Join the game to play.\n", game.gameName(), gameId.get("gameID"));
        }
        return true;
    }
    public ArrayList<GameData> list() throws Exception {
        if (authCheck()) {
            System.out.println("Authorization error. Please restart your client.");
            return null;
        }
        System.out.println("Fetching Games.");
        String urlstring = "http://localhost:" + port + "/game";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI(urlstring))
                .GET()
                .header("Authorization", authData.authToken())
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 500) {
            System.out.println("Server Error. Please try again.");
        } else if (response.statusCode() == 400) {
            System.out.println("Missing Information. Please reenter information and try again.");
        } else if (response.statusCode() == 401) {
            System.out.println("Missing Authorization. Please log out, log back in, and try again.");
        } else if (response.statusCode() == 200) {
            Type listType = new TypeToken<Map<String, List<GameData>>>(){}.getType();

            // todo: see if this type error shows up again
            Map<String, ArrayList<GameData>> gamesMap =  new Gson().fromJson(response.body(), listType);
            renderer.list(gamesMap.get("games"));
            return gamesMap.get("games");
        }
    return null;
    }

    //----- Websocket -----
    public boolean observe(String[] args) throws Exception {
        gameplayManager = new GameplayManager(port, Integer.parseInt(args[1]), authData, renderer, "WHITE");
        return true;
    }
    public boolean join(String[] args) throws Exception {
        if (args.length < 3){
            System.out.println("Missing arguments. Please enter new data.");
        }
        System.out.println("Joining Game");
        JoinRequestData requestData = new JoinRequestData(Integer.parseInt(args[1]), args[2], authData.username());
        var jsonBody = new Gson().toJson(requestData);
        String urlstring = "http://localhost:" + port + "/game";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI(urlstring))
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .header("Content-Type", "application/json")
                .header("Authorization", authData.authToken())
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 500) {
            System.out.println("Server Error. Please try again.");
        } else if (response.statusCode() == 400) {
            System.out.println("Missing Information. Please reenter information and try again.");
        } else if (response.statusCode() == 401) {
            System.out.println("Missing Authorization. Please log out, log back in, and try again.");
        } else if (response.statusCode() == 403) {
            System.out.println("Slot already full. Please try a different game.");
        } else if (response.statusCode() == 200) {
            gameplayManager = new GameplayManager(port, Integer.parseInt(args[1]),
                    authData, renderer, requestData.playerColor());
            return true;
        }
    return false;
    }
    public void redraw() {
        gameplayManager.redraw();
    }
    public boolean leave() {
        try{
            Boolean state = gameplayManager.leave();
            System.out.println("Left Game. Type 'List' for available games or Quit");
            return state;
        } catch (Exception e) {
            System.out.println("error");
        }
        return false;
    }

    public void move(String [] args) {
        var position = args[1].toCharArray();
        Map<String, Integer> letters = Map.of(
                "a", 1, "b", 2, "c", 3, "d", 4, "e", 5, "f",6, "g", 7, "h", 8);
        Map<String, Integer> numbers = Map.of(
                "1", 1, "2", 2, "3", 3, "4", 4, "5", 5, "6",6, "7", 7, "8", 8);
        ChessMove parsedMove = null;
        try {
            ChessPosition origin = new ChessPosition(
                    numbers.get(Character.toString(position[1])), letters.get(Character.toString(position[0])));
            ChessPosition destination = new ChessPosition(
                    numbers.get(Character.toString(position[3])), letters.get(Character.toString(position[2])));
            ChessPiece.PieceType promotion = (args.length>2) ?  parsePromotion(args[2]):null;
            parsedMove = new ChessMove(origin, destination, promotion);
            gameplayManager.move(parsedMove);
        } catch (Exception e) {
            System.out.println("Invalid Move. Please try again. ");
        }
    }



    public void resign() throws IOException {
        System.out.println("Are you sure you would like to resign? [y | n]");
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String input = reader.readLine();
        if (Objects.equals(input, "y")){
            gameplayManager.resign();
        }

    }
    public void highlight(String[] input) {
        gameplayManager.highlight(input[1]);
    }
    public boolean quit() {
        return true;
    }

// ---------- helpers ----------

    private boolean authCheck(){
        return authData == null;
    }
    private ChessPiece.PieceType parsePromotion(String rawInput) {
        if (Pattern.matches("^[Bb]ishop", rawInput)) {
            return ChessPiece.PieceType.BISHOP;
        } else if (Pattern.matches("^[Qq]een", rawInput)) {
            return ChessPiece.PieceType.QUEEN;
        } else if (Pattern.matches("^[Rr]ook", rawInput)) {
            return ChessPiece.PieceType.ROOK;
        } else if (Pattern.matches("^[Kk]night", rawInput)) {
            return ChessPiece.PieceType.KNIGHT;
        } else {
            return null;
        }
    }
}
