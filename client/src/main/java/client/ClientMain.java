package client;

import model.GameData;
import ui.Renderer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;

public class ClientMain {

    public static ServerFacade facade = new ServerFacade(8080);
    public static Renderer renderer = new Renderer();
    public enum States {NO_LOGIN, LOGGED_IN, GAMEPLAY}
    public enum RenderType {WHITE, BLACK, OBSERVE}
    public static HashMap<Function<String, Boolean>, String> validCommands;
    public static GameData activeGame = null;
    public static String activeUser = null;
    private static States userState = States.NO_LOGIN;
    private static RenderType renderType = RenderType.OBSERVE;
    static HashMap<Integer, String> idMap = null;

    private static void initializeCommands() {
        validCommands = new HashMap<>();
        validCommands.put(x -> Pattern.matches("^[Hh]elp|^h", x), "help");
        validCommands.put(x -> Pattern.matches("^[Qq]uit|^q$", x), "quit");
        validCommands.put(x -> Pattern.matches("^[Ll]ogin$", x), "login");
        validCommands.put(x -> Pattern.matches("^[Rr]egister", x), "register");
        validCommands.put(x -> Pattern.matches("^[Ll]ogout", x), "logout");
        validCommands.put(x -> Pattern.matches("^[Cc]reate|^[Cc]reate [Gg]ame", x), "create");
        validCommands.put(x -> Pattern.matches("^[Ll]ist|^[Ll]ist [Gg]ames?", x), "list");
        validCommands.put(x -> Pattern.matches("^[Pp]lay|^[Pp]lay game", x), "play");
        validCommands.put(x -> Pattern.matches("^[Oo]bserve|^[Oo]bserve [Gg]ame", x), "observe");
        validCommands.put(x -> Pattern.matches("^[Ll]eave$|^[Rr]esign$", x), "leave");
        validCommands.put(x -> Pattern.matches("^[Yy]|^[Yy]es", x), "confirm");
        validCommands.put(x -> Pattern.matches("^[Nn]o?", x), "deny");
    }

// ---------- REPL ----------

    public static void main(String[] args) throws Exception {
        initializeCommands();
        renderer.introString();
        while (true) {
            if (userState !=States.GAMEPLAY) {
                String[] input = readInput();
                switch (input[0]) {
                    case ("quit"):
                        quit();
                        break;
                    case ("help"):
                        renderer.help(userState);
                    case ("register"):
                        register(input);
                        break;
                    case ("login"):
                        login(input);
                        break;
                    case ("logout"):
                        logout();
                        break;
                    case ("create"):
                        create(input);
                        break;
                    case ("list"):
                        list();
                        break;
                    case ("play"):
                        join(input);
                        break;
                    default:
                        renderer.invalidCommand();
                        break;
                }
            }
            if (userState == States.GAMEPLAY){
                String[] input = inGameReader();

            }
        }
    }

// ---------- Parsers ----------
    // todo: identify where exception could be thrown
    private static String[] readInput() throws IOException {
        //Read Input
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String input = reader.readLine();

        //Convert to ArgsVector
        for (HashMap.Entry<Function<String, Boolean>, String> entry : validCommands.entrySet()) {
            String[] splitInput = input.split(" ");
            //lambda to see if the function is right
            if (entry.getKey().apply(splitInput[0])) {
                String[] inputConversion = new String[splitInput.length];
                inputConversion[0] = entry.getValue();
                if (splitInput.length == 1) {
                    return inputConversion;
                } else {
                    if (Pattern.matches("^games?$", splitInput[1])) {
                        System.arraycopy(splitInput, 2, inputConversion, 1, splitInput.length - 2);
                    } else {
                        System.arraycopy(splitInput, 1, inputConversion, 1, splitInput.length - 1);
                    }
                }
                return inputConversion;
            }
        }
        // invalid command
        renderer.invalidCommand();
        return new String[]{"bad"};
    }
    private static String[] inGameReader() throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String input = reader.readLine();
        String[] splitInput = input.split(" ");

        return splitInput;
    }

    //--------- Helpers ---------
    private static void quit() throws IOException {
        System.out.println("Are you sure you would like to quit? [Yes | No]");
        String in = readInput()[0];
        if (Objects.equals(in, "confirm")) {
            if (userState == States.LOGGED_IN) {
                try {
                    if (facade.logout()) {
                        userState = States.NO_LOGIN;
                        System.out.println("Goodbye!");
                        System.exit(0);
                    }
                } catch (Exception e) {
                    System.out.println("Server Error. Please restart.");
                }
            } else if (userState == States.GAMEPLAY){
                facade.leave();
            } else {
                System.out.println("Goodbye!");
                System.exit(0);
            }
        }
    }
    private static void register(String[] input){
        if(userState!= States.LOGGED_IN){
            renderer.invalidCommand();
            return;
        }
        try {
            if (facade.register(input)) {
                userState = States.LOGGED_IN;
            }
        } catch (Exception e) {
            System.out.println("Server Error. Please restart.");
        }
    }
    private static void login(String[] input){
        if (userState != States.NO_LOGIN){
            System.out.println("Already logged in. Create or Join a game, or type 'help'");
            return;
        }
        try {
            if (facade.login(input)) {
                userState = States.LOGGED_IN;
                activeUser = input[1];
            }
        } catch (Exception e) {
            System.out.println("Server Error. Please restart.");
        }
    }
    private static void logout(){
        if (userState!=States.LOGGED_IN){
            renderer.invalidCommand();
        }
        try {
            if (facade.logout()) {
                userState = States.NO_LOGIN;
            }
        } catch (Exception e) {
            System.out.println("Server Error. Please restart.");
        }
    }
    private static void create(String[] input) {
        if(userState!= States.LOGGED_IN){
            renderer.invalidCommand();
            return;
        }
        try {
            facade.create(input);
        } catch (Exception e) {
            System.out.println("Server Error. Please restart.");
        }
    }
    private static void list() {
        if(userState!= States.LOGGED_IN){
            renderer.invalidCommand();
            return;
        }
        try {
            var gamesList = facade.list();
            ArrayList<GameData> gamesListMod = new ArrayList<>();

            idMap = new HashMap<>();
            int i = 0;
            for (GameData game : gamesList){
                i++;
                idMap.put(i+1, game.gameID().toString());
                gamesListMod.add(new GameData(i, game.whiteUsername(), game.blackUsername(), game.gameName(), game.game()));;
            }

            renderer.list(gamesListMod);
        } catch (Exception e) {
            System.out.println("Server Error. Please restart.");
        }
    }
    private static void join(String[] input) throws Exception {
        if(userState!= States.LOGGED_IN){
            renderer.invalidCommand();
            return;
        }
        activeGame = facade.join(input);
        renderType = Objects.equals(input[3], "BLACK") ? RenderType.WHITE : RenderType.BLACK;


    }
    private static void observe(String[] input) throws Exception {
        if(userState!= States.LOGGED_IN){
            renderer.invalidCommand();
            return;
        }
        activeGame = facade.observe(input);
    }
}
