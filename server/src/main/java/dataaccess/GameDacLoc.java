package dataaccess;

import chess.ChessGame;
import exceptions.DataAccessException;
import exceptions.DataConflictException;
import model.GameData;
import model.JoinRequestData;

import java.util.*;


public class GameDacLoc implements GameDAC {

    // Globals
    HashMap<Integer, GameData> gamesMap;
    List<GameData> listGamesMap;
    private static final int MAX_GAMES = 9999;

    public GameDacLoc() {
        gamesMap = new HashMap<>();
        listGamesMap = new ArrayList<>();
    }

    public Integer createGame(String gameName) {
        Random rng = new Random();
        Integer gameID = rng.nextInt(MAX_GAMES);
        ChessGame newGame = new ChessGame();

        GameData gameData = new GameData(gameID, null, null, gameName, newGame, GameData.Status.ACTIVE);
        gamesMap.put(gameID, gameData);
        GameData listGameData = new GameData(gameID, null, null, gameName, null, GameData.Status.ACTIVE);
        listGamesMap.add(listGameData);

        return gameID;
    }

    public List<GameData> listGames(){
        return listGamesMap;
    }

    public GameData getGame(Integer gameID) {
        return gamesMap.get(gameID);
    }


    public void joinGame(JoinRequestData joinRequestData) throws DataConflictException, DataAccessException {
        GameData target = gamesMap.get(joinRequestData.gameID());
        if (target==null){
            throw new DataAccessException("game doesn't exist");
        }
        if (Objects.equals(joinRequestData.playerColor(), "BLACK")) {
            if (target.blackUsername() != null && joinRequestData.userName() != null){
                throw new DataConflictException("slot already taken");
            }
            GameData updatedGame = new GameData(target.gameID(), target.whiteUsername(),
                    joinRequestData.userName(), target.gameName(), target.game(), target.status());
            gamesMap.replace(joinRequestData.gameID(), updatedGame);
            listGamesMap.remove(new GameData(target.gameID(), target.whiteUsername(),
                    target.blackUsername(), target.gameName(), null, target.status()));
            listGamesMap.add(new GameData(target.gameID(), target.whiteUsername(),
                    joinRequestData.userName(), target.gameName(), null, target.status()));

        } else {

            if (target.whiteUsername() != null && joinRequestData.userName() != null){
                throw new DataConflictException("slot already taken");
            }
            GameData updatedGame = new GameData(target.gameID(), joinRequestData.userName(),
                    target.blackUsername(), target.gameName(), target.game(), target.status());
            gamesMap.replace(joinRequestData.gameID(), updatedGame);
            listGamesMap.remove(new GameData(target.gameID(), target.whiteUsername(),
                    target.blackUsername(), target.gameName(), null, target.status()));
            listGamesMap.add(new GameData(target.gameID(), joinRequestData.userName(),
                    target.blackUsername(), target.gameName(), null, target.status()));
        }
    }

    public void deleteAll() {
        gamesMap.clear();
        listGamesMap.clear();
    }
}
