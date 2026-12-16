package com.shiroboz.game.service;

import com.shiroboz.game.board.BoardConfig;
import com.shiroboz.game.board.BoardLoader;
import com.shiroboz.game.engine.GameInitializer;
import com.shiroboz.game.engine.MoveValidator;
import com.shiroboz.game.engine.TurnManager;
import com.shiroboz.game.engine.ai.AiLearningMemory;
import com.shiroboz.game.engine.ai.AiMoveSelector;
import com.shiroboz.game.model.AiDifficulty;
import com.shiroboz.game.model.GameMode;
import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.GameStatus;
import com.shiroboz.game.model.Player;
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
    private final AiMoveSelector aiMoveSelector;
    private final AiLearningMemory aiLearningMemory;

    public GameService(
            GameInitializer gameInitializer,
            TurnManager turnManager,
            MoveValidator moveValidator,
            BoardLoader boardLoader,
            AiMoveSelector aiMoveSelector,
            AiLearningMemory aiLearningMemory) {
        this.gameInitializer = gameInitializer;
        this.turnManager = turnManager;
        this.moveValidator = moveValidator;
        this.boardLoader = boardLoader;
        this.aiMoveSelector = aiMoveSelector;
        this.aiLearningMemory = aiLearningMemory;
    }

    public BoardConfig getBoardConfig() {
        return boardLoader.getBoardConfig();
    }

    public GameState createNewGame() {
        return createNewGame(GameMode.TWO_PLAYER, null, AiDifficulty.MEDIUM);
    }

    public GameState createNewGame(GameMode mode, Player humanPlayer, AiDifficulty difficulty) {
        GameState game = gameInitializer.initializeNewGame(mode, humanPlayer, difficulty);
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
        return executeAndLearn(game, from, to, true);
    }

    public TurnManager.MoveResult makeAiMove(String gameId) {
        GameState game = getGame(gameId);
        if (game.getMode() != GameMode.VS_AI) {
            return TurnManager.MoveResult.rejected("AI move is only available in VS_AI mode", game);
        }
        if (game.getCurrentTurn() == game.getHumanPlayer()) {
            return TurnManager.MoveResult.rejected("It is currently the human player's turn", game);
        }
        AiMoveSelector.AiMove move = aiMoveSelector.selectBestMove(game);
        return executeAndLearn(game, move.from(), move.to(), false);
    }

    private TurnManager.MoveResult executeAndLearn(GameState game, String from, String to, boolean isHuman) {
        Player movingPlayer = game.getCurrentTurn();
        String stateBefore = aiMoveSelector.buildStateKey(game);
        TurnManager.MoveResult result = turnManager.makeMove(game, from, to);

        if (result.valid()) {
            aiLearningMemory.recordMove(game.getGameId(), stateBefore, movingPlayer, from, to, isHuman);

            List<String> recent = game.getRecentStateKeys();
            recent.add(aiMoveSelector.buildStateKey(game));
            if (recent.size() > 12) {
                recent.remove(0);
            }

            if ((game.getStatus() == GameStatus.GOATS_WON || game.getStatus() == GameStatus.LIONS_WON)
                    && game.getWinner() != null) {
                aiLearningMemory.onGameFinished(game.getGameId(), game.getWinner());
            }
        }
        return result;
    }
}
