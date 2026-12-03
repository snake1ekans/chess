package ui;
import chess.*;
import client.ClientMain;
import model.GameData;

import java.util.*;

public class Renderer {

    static final String EMPTY_WHITE = EscapeSequences.SET_BG_COLOR_WHITE + " " + EscapeSequences.EMPTY + " ";
    static final String EMPTY_BLACK = EscapeSequences.SET_BG_COLOR_BLACK + " " + EscapeSequences.EMPTY + " ";
    static final String EMPTY_VALID = EscapeSequences.SET_BG_COLOR_DARK_GREEN + " " + EscapeSequences.EMPTY + " ";
    static final String EMPTY_SELECT = EscapeSequences.SET_BG_COLOR_BLUE + " " + EscapeSequences.EMPTY + " ";
    static final String OPEN_WHITE = EscapeSequences.SET_BG_COLOR_WHITE + " ";
    static final String OPEN_BLACK = EscapeSequences.SET_BG_COLOR_BLACK + " ";
    static final String OPEN_VALID = EscapeSequences.SET_BG_COLOR_DARK_GREEN + " ";
    static final String OPEN_SELECT = EscapeSequences.SET_BG_COLOR_BLUE + " ";
    private enum SquareTypes {
        NORMAL,
        SELECTED,
        VALID
    }


    // ---------- Static Renders ----------
    public void introString() {
        System.out.println("Welcome to this glorious mess. Please Log In, Register, or Type 'Help' for assistance.");
    }
    public void invalidCommand() {
        System.out.println("Invalid command. Please enter a valid command or type 'help' for a list of commands.");
    }
    public void help(ClientMain.States state) {
        //universal commands
        System.out.println("Here are the current valid commands:");
        System.out.println("\t- help (h) - prints out the help menu with available commands");
        System.out.println("\t- quit (q) - quits the game, logs you out, and quits the program");

        //specific to no_login
        if (state == ClientMain.States.NO_LOGIN) {
            System.out.println("\t- register [username] [password] [email] - registers a new user");
            System.out.println("\t- login [username] [password] - logs in an existing user");
        } else if (state == ClientMain.States.LOGGED_IN) {
            System.out.println("\t- logout - logs you out");
            System.out.println("\t- create game [Game Name] - creates a new game");
            System.out.println("\t- list games - lists all games, players, and IDs");
            System.out.println("\t- play game [Game ID] [WHITE | BLACK] - Joins the game with the given Game ID and chosen position");
            System.out.println("\t- observe game [Game ID] - allows you to spectate the game with the given Game ID");
        } else if (state == ClientMain.States.GAMEPLAY){
            System.out.println("\t- redraw - redraws the active chess board");
            System.out.println("\t- leave - leaves the game without resigning");
            System.out.println("\t- move [piece, new position] - moves the selected piece to the given square\n\t\t" +
                    "-example: move d3d7");
            System.out.println("\t- resign - forfeits the game");
            System.out.println("\t- highlight [piece] - highlights the possible moves for the selected piece");
        } else if (state == ClientMain.States.OBSERVE){
            System.out.println("\t- redraw - redraws the active chess board");
            System.out.println("\t- leave - leaves the game without resigning");
            System.out.println("\t- highlight [piece] - highlights the possible moves for the selected piece");
        }

    }

// ---------- Dynamic Rendering ----------
    public void list(ArrayList<GameData> games) {
        //todo: potential for status
        System.out.print(EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_BLACK + EscapeSequences.SET_TEXT_BOLD);
        System.out.print("|  ID  |  NAME  |  WHITE  |  BLACK  | OPEN | STATUS |  " +
                EscapeSequences.RESET_BG_COLOR + EscapeSequences.RESET_TEXT_COLOR + "\n");
        System.out.print(EscapeSequences.RESET_TEXT_BOLD_FAINT);

        for (GameData game : games) {
            //test if game is open
            String whiteRender = game.whiteUsername() == null ? EscapeSequences.SET_TEXT_COLOR_GREEN + "OPEN"
                    : EscapeSequences.SET_TEXT_COLOR_RED + game.whiteUsername();
            String blackRender = game.blackUsername() == null ? EscapeSequences.SET_TEXT_COLOR_GREEN + "OPEN" + " "
                    : EscapeSequences.SET_TEXT_COLOR_RED + game.blackUsername() + " ";
            boolean open = game.whiteUsername() == null || game.blackUsername() == null;
            boolean playable = game.status() == GameData.Status.ACTIVE;

            System.out.print(EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_BLACK + "| ");
            System.out.print(EscapeSequences.SET_TEXT_COLOR_BLUE + game.gameID());
            System.out.print(EscapeSequences.SET_TEXT_COLOR_BLACK + " | ");
            System.out.print(EscapeSequences.SET_TEXT_COLOR_BLUE + game.gameName());
            System.out.print(EscapeSequences.SET_TEXT_COLOR_BLACK + " |");

            //White player
            System.out.print(EscapeSequences.SET_TEXT_COLOR_BLACK + EscapeSequences.SET_TEXT_ITALIC +
                    EscapeSequences.WHITE_QUEEN + whiteRender);
            System.out.print(EscapeSequences.SET_TEXT_COLOR_BLACK + EscapeSequences.RESET_TEXT_ITALIC + " | ");
            //Black Player
            System.out.print(EscapeSequences.SET_BG_COLOR_BLACK + EscapeSequences.SET_TEXT_ITALIC +
                    EscapeSequences.SET_TEXT_COLOR_WHITE + EscapeSequences.BLACK_QUEEN + blackRender);
            System.out.print(EscapeSequences.RESET_TEXT_ITALIC + EscapeSequences.SET_BG_COLOR_WHITE +
                    EscapeSequences.SET_TEXT_COLOR_BLACK + " | ");
            //Vacancy status
            if (game.status() != GameData.Status.ACTIVE){
                System.out.print(EscapeSequences.SET_TEXT_COLOR_BLUE + EscapeSequences.SET_TEXT_ITALIC + "VIEW");
            } else if (open) {
                System.out.print(EscapeSequences.SET_TEXT_COLOR_GREEN + EscapeSequences.SET_TEXT_ITALIC + "OPEN");
            } else {
                System.out.print(EscapeSequences.SET_TEXT_COLOR_RED + EscapeSequences.SET_TEXT_ITALIC + "FULL ");
            }
            System.out.print(EscapeSequences.RESET_TEXT_ITALIC + EscapeSequences.SET_TEXT_COLOR_BLACK + " | ");
            //Progress status
            if (playable) {
                System.out.print(EscapeSequences.SET_TEXT_COLOR_GREEN + EscapeSequences.SET_TEXT_ITALIC + game.status());
            } else {
                System.out.print(EscapeSequences.SET_TEXT_COLOR_RED + EscapeSequences.SET_TEXT_ITALIC + game.status());
            }
            System.out.print(EscapeSequences.RESET_TEXT_ITALIC + EscapeSequences.SET_TEXT_COLOR_BLACK + " | "
                    + EscapeSequences.RESET_BG_COLOR + "\n" + EscapeSequences.RESET_TEXT_COLOR);
        }
    }
    public void renderBoard(ChessGame game, String validMovePiece, ChessGame.TeamColor color){
        if (Objects.equals(color, ChessGame.TeamColor.WHITE)){
            renderBoardWhite(game, validMovePiece);
        } else {
            renderBoardBlack(game, validMovePiece);
        }
    }
    private void renderBoardWhite(ChessGame game, String validMovePiece) {
        // Get the board and valid moves if applicable
        ChessBoard board = game.getBoard();
        Collection<ChessMove> validMovesVector = null;
        ChessPosition piecePosition = null;
        if (validMovePiece!= null){
            piecePosition = parsePosition(validMovePiece);
            if (board.getPiece(piecePosition) != null){
                validMovesVector = game.validMoves(parsePosition(validMovePiece));
            }
        }

        System.out.print("\033[H\033[2J");
        System.out.flush();

        System.out.print(EMPTY_BLACK  + "   a    b    c    d    e    f    g    h  "
                + EMPTY_BLACK + EscapeSequences.RESET_BG_COLOR + "\n");
        for (int i=8; i>0; i--){ // iterate column-wise
            String rowString = OPEN_BLACK + "  " + i + "  ";
            for (int j=1; j<9; j++){// iterate row-wise
                ChessPosition renderPosition = new ChessPosition (i,j);
                ChessMove move = new ChessMove(piecePosition, renderPosition, null);
                if (piecePosition!= null &&
                        piecePosition.getColumn() == renderPosition.getColumn() &&
                        piecePosition.getRow() == renderPosition.getRow()){
                    rowString = rowString.concat(renderSquare(board, renderPosition, SquareTypes.SELECTED));
                } else if (validMovesVector != null && validMovesVector.contains(move)){
                    rowString = rowString.concat(renderSquare(board, renderPosition, SquareTypes.VALID));
                } else {
                    rowString = rowString.concat(renderSquare(board, renderPosition, SquareTypes.NORMAL));
                }
            }
            rowString = rowString.concat(OPEN_BLACK + " " + i + "  ");
            rowString = rowString.concat(EscapeSequences.RESET_BG_COLOR+"\n");
            System.out.print(rowString);
        }
        System.out.print(EMPTY_BLACK  + "   a    b    c    d    e    f    g    h  "
                + EMPTY_BLACK + EscapeSequences.RESET_BG_COLOR + "\n");
    }
    private void renderBoardBlack(ChessGame game, String validMovePiece) {
        // Get the board and valid moves if applicable
        ChessBoard board = game.getBoard();
        Collection<ChessMove> validMovesVector = null;
        ChessPosition piecePosition = null;
        if (validMovePiece != null) {
            piecePosition = parsePosition(validMovePiece);
            if (board.getPiece(piecePosition) != null) {
                validMovesVector = game.validMoves(parsePosition(validMovePiece));
            }
        }

        System.out.print("\033[H\033[2J");
        System.out.flush();

        System.out.print(EMPTY_BLACK + "   h    g    f    e    d    c    b    a  "
                + EMPTY_BLACK + EscapeSequences.RESET_BG_COLOR + "\n");
        for (int i = 1; i < 9; i++) { // iterate column-wise
            String rowString = OPEN_BLACK + "  " + i + "  ";
            for (int j = 8; j>0; j--) {// iterate row-wise
                ChessPosition renderPosition = new ChessPosition (i,j);
                ChessMove move = new ChessMove(piecePosition, renderPosition, null);
                if (piecePosition!= null &&
                        piecePosition.getColumn() == renderPosition.getColumn() &&
                        piecePosition.getRow() == renderPosition.getRow()){
                    rowString = rowString.concat(renderSquare(board, renderPosition, SquareTypes.SELECTED));
                } else if (validMovesVector != null && validMovesVector.contains(move)){
                    rowString = rowString.concat(renderSquare(board, renderPosition, SquareTypes.VALID));
                } else {
                    rowString = rowString.concat(renderSquare(board, renderPosition, SquareTypes.NORMAL));
                }
            }
            rowString = rowString.concat(OPEN_BLACK + " " + i + "  ");
            rowString = rowString.concat(EscapeSequences.RESET_BG_COLOR + "\n");
            System.out.print(rowString);
        }
        System.out.print(EMPTY_BLACK + "   h    g    f    e    d    c    b    a  "
                + EMPTY_BLACK + EscapeSequences.RESET_BG_COLOR + "\n");
    }

    // ----------- Helpers ----------
    private String renderSquare(ChessBoard board, ChessPosition position, SquareTypes type) {
        String rowString = "";
        ChessPiece piece = board.getPiece(position);
        ChessGame.TeamColor pieceColor;
        boolean blackSquareCheck = ((10+position.getRow()-position.getColumn())%2 == 0);
    // Render an empty square
        if (piece == null) {
            rowString = switch (type){
                case NORMAL -> rowString.concat(blackSquareCheck ? EMPTY_BLACK : EMPTY_WHITE);
                case VALID -> rowString.concat(EMPTY_VALID);
                case SELECTED -> rowString.concat(EMPTY_SELECT);
            };
            return rowString;
        } else {
            pieceColor = piece.getTeamColor();
        }
    // Render a square with a piece in it
        rowString = switch (type){
            case NORMAL -> rowString.concat(blackSquareCheck ? OPEN_BLACK : OPEN_WHITE);
            case VALID -> rowString.concat(OPEN_VALID);
            case SELECTED -> rowString.concat(OPEN_SELECT);
        };
        rowString = switch (piece.getPieceType()) {
            case ChessPiece.PieceType.BISHOP -> rowString.concat(pieceColor == ChessGame.TeamColor.BLACK ?
                    EscapeSequences.BLACK_BISHOP : EscapeSequences.WHITE_BISHOP);
            case ChessPiece.PieceType.PAWN -> rowString.concat(pieceColor == ChessGame.TeamColor.BLACK ?
                    EscapeSequences.BLACK_PAWN : EscapeSequences.WHITE_PAWN);
            case ChessPiece.PieceType.KING -> rowString.concat(pieceColor == ChessGame.TeamColor.BLACK ?
                    EscapeSequences.BLACK_KING : EscapeSequences.WHITE_KING);
            case ChessPiece.PieceType.QUEEN -> rowString.concat(pieceColor == ChessGame.TeamColor.BLACK ?
                    EscapeSequences.BLACK_QUEEN : EscapeSequences.WHITE_QUEEN);
            case ChessPiece.PieceType.ROOK -> rowString.concat(pieceColor == ChessGame.TeamColor.BLACK ?
                    EscapeSequences.BLACK_ROOK : EscapeSequences.WHITE_ROOK);
            case ChessPiece.PieceType.KNIGHT -> rowString.concat(pieceColor == ChessGame.TeamColor.BLACK ?
                    EscapeSequences.BLACK_KNIGHT : EscapeSequences.WHITE_KNIGHT);
        };
        rowString = rowString.concat(" ");
        return rowString;
    }
    private ChessPosition parsePosition(String parse){
        var position = parse.toCharArray();
        Map<String, Integer> letters = Map.of(
                "a", 1, "b", 2, "c", 3, "d", 4, "e", 5, "f",6, "g", 7, "h", 8);
        Map<String, Integer> numbers = Map.of(
                "1", 1, "2", 2, "3", 3, "4", 4, "5", 5, "6",6, "7", 7, "8", 8);
        return new ChessPosition(numbers.get(Character.toString(position[1])), letters.get(Character.toString(position[0])));
    }
}
