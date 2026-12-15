package com.shiroboz.game.service;

import com.shiroboz.game.board.BoardConfig;
import com.shiroboz.game.board.BoardLoader;
import com.shiroboz.game.engine.GameInitializer;
import com.shiroboz.game.engine.MoveValidator;
import com.shiroboz.game.engine.TurnManager;
import com.shiroboz.game.model.GameState;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameService {
    private final Map<String, GameState> games = new ConcurrentHashMap<>();
    private final GameInitializer gameInitializer;
    private final TurnManager turnManager;
    private final MoveValidator moveValidator;
    private final BoardLoader boardLoader;

    public GameService(
            GameInitializer gameInitializer,
            TurnManager turnManager,
            MoveValidator moveValidator,
            BoardLoader boardLoader) {
        this.gameInitializer = gameInitializer;
        this.turnManager = turnManager;
        this.moveValidator = moveValidator;
        this.boardLoader = boardLoader;
    }

    public BoardConfig getBoardConfig() {
        return boardLoader.getBoardConfig();
    }

    public GameState createNewGame() {
        GameState game = gameInitializer.initializeNewGame();
        games.put(game.getGameId(), game);
        return game;
    }

    public GameState getGame(String gameId) {
        GameState game = games.get(gameId);
        if (game == null) {
            throw new NoSuchElementException("Game not found: " + gameId);
        }
        return game;
    }

    public List<String> getValidMoves(String gameId, String from) {
        return moveValidator.getValidDestinations(getGame(gameId), from);
    }

    public TurnManager.MoveResult makeMove(String gameId, String from, String to) {
        GameState game = getGame(gameId);
        return turnManager.makeMove(game, from, to);
    }
}
