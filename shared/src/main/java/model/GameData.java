package model;
import chess.ChessGame;

public record GameData(Integer gameID, String whiteUsername, String blackUsername, String gameName, ChessGame game, Status status){
    public enum Status {
        ACTIVE,
        VIC_W,
        VIC_B,
        STALE
    }
}
