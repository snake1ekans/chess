package client;

import chess.ChessGame;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;

public class ClientMain {

    public static ServerFacade facade = new ServerFacade(8080);
    public enum States {NO_LOGIN, LOGGED_IN, GAMEPLAY, OBSERVE}
    public static HashMap<Function<String, Boolean>, String> validCommands;
    public static HashMap<Function<String, Boolean>, String> gameplayCommands;
    private static States userState = States.NO_LOGIN;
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
        gameplayCommands = new HashMap<>();
        gameplayCommands.put(x -> Pattern.matches("^[Hh]elp|^h", x), "help");
        gameplayCommands.put(x -> Pattern.matches("^[Rr]edraw|^r", x), "redraw");
        gameplayCommands.put(x -> Pattern.matches("^[Ll]eave|^l", x), "leave");
        gameplayCommands.put(x -> Pattern.matches("^[Mm]ove|^m", x), "move");
        gameplayCommands.put(x -> Pattern.matches("^[Rr]esign|^r", x), "resign");
        gameplayCommands.put(x -> Pattern.matches("^[Hh]ighlight", x), "highlight");
    }

// ---------- REPL ----------

    public static void main(String[] args) throws Exception {
        initializeCommands();
        ServerFacade.renderer.introString();
        while (true) {
            if (userState == States.NO_LOGIN || userState == States.LOGGED_IN) {
                String[] input = readInput();
                switch (input[0]) {
                    case ("quit"):
                        quit();
                        break;
                    case ("help"):
                        facade.help(userState);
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
                    case ("observe"):
                        observe(input);
                        break;
                    default:
                        ServerFacade.renderer.invalidCommand();
                        break;
                }
            }
            if (userState == States.GAMEPLAY){
                String[] input = inGameReader();
                switch (input[0]) {
                    case ("help"):
                        facade.help(userState);
                        break;
                    case ("redraw"):
                        facade.redraw();
                        break;
                    case ("leave"):
                        if (facade.leave()){
                            userState = States.LOGGED_IN;
                        }
                        break;
                    case ("move"):
                        facade.move(input);
                        break;
                    case ("resign"):
                        facade.resign();
                        break;
                    case ("highlight"):
                        facade.highlight(input);
                        break;
                    default:
                        ServerFacade.renderer.invalidCommand();
                }
            }
            if (userState == States.OBSERVE){
                String[] input = inGameReader();
                switch (input[0]) {
                    case ("help"):
                        facade.help(userState);
                        break;
                    case ("leave"):
                        if (facade.leave()) {
                            userState = States.LOGGED_IN;
                        }
                        break;
                    case ("redraw"):
                        facade.redraw();
                        break;
                    case ("highlight"):
                        facade.highlight(input);
                        break;
                    default:
                        ServerFacade.renderer.invalidCommand();
                }
            }
        }
    }

// ---------- Parsers ----------

    private static String[] readInput() throws IOException {
        //Read Input
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String input = reader.readLine();
        String[] splitInput = input.split(" ");

        //Convert to ArgsVector
        for (var entry : validCommands.entrySet()) {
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
        ServerFacade.renderer.invalidCommand();
        return new String[]{"bad"};
    }
    private static String[] inGameReader() throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String input = reader.readLine();
        String[] splitInput = input.split(" ");

        for (var entry : gameplayCommands.entrySet()) {
            if (entry.getKey().apply(splitInput[0])){
                String[] inputConversion = new String[splitInput.length];
                inputConversion[0] = entry.getValue();
                if (Objects.equals(entry.getValue(), "move") ||
                        Objects.equals(entry.getValue(), "highlight") &&
                        inputConversion.length > 1) {
                    inputConversion[1] = splitInput[1];
                } else {
                    return new String[]{"bad"};
                }
                if (Objects.equals(entry.getValue(), "move")) {
                    if (entry.getValue().length() > 2) {
                        inputConversion[2] = splitInput[2];
                    }
                }

                return inputConversion;
            }
        }
        return new String[]{"bad"};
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
        if(userState!= States.NO_LOGIN){
            ServerFacade.renderer.invalidCommand();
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
            }
        } catch (Exception e) {
            System.out.println("Server Error. Please restart.");
        }
    }
    private static void logout(){
        if (userState!=States.LOGGED_IN){
            ServerFacade.renderer.invalidCommand();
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
            ServerFacade.renderer.invalidCommand();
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
           ServerFacade.renderer.invalidCommand();
            return;
        }
        try {
            facade.list();
        } catch (Exception e) {
            System.out.println("Server Error. Please restart.");
        }
    }
    private static void join(String[] input) throws Exception {
        if(userState!= States.LOGGED_IN){
            ServerFacade.renderer.invalidCommand();
            return;
        }
        if (facade.join(input)) {
            userState = States.GAMEPLAY;
        }
    }
    private static void observe(String[] input) throws Exception {
        if(userState!= States.LOGGED_IN){
            ServerFacade.renderer.invalidCommand();
            return;
        }
        if (facade.observe(input)) {
            userState = States.OBSERVE;
        }
    }
}
