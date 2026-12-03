package websocket.commands;
import chess.ChessGame;
import chess.ChessMove;

public class MakeMoveCommand extends UserGameCommand {
    public ChessMove move;
    public MakeMoveCommand(CommandType commandType, String authToken, Integer gameID, ChessGame.TeamColor teamColor, ChessMove move) {
        super(commandType, authToken, gameID, teamColor);
        this.move = move;
    }
}
