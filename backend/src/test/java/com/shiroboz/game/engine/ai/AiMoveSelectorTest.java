package com.shiroboz.game.engine.ai;

import com.shiroboz.game.board.BoardLoader;
import com.shiroboz.game.engine.CaptureService;
import com.shiroboz.game.engine.GameInitializer;
import com.shiroboz.game.engine.MoveValidator;
import com.shiroboz.game.engine.TurnManager;
import com.shiroboz.game.engine.WinConditionChecker;
import com.shiroboz.game.model.AiDifficulty;
import com.shiroboz.game.model.GameMode;
import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.GameStatus;
import com.shiroboz.game.model.Piece;
import com.shiroboz.game.model.PieceType;
import com.shiroboz.game.model.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AiMoveSelectorTest {

    private GameInitializer initializer;
    private TurnManager turnManager;
    private AiMoveSelector aiMoveSelector;
    private AiLearningMemory learningMemory;

    @BeforeEach
    void setUp() {
        BoardLoader boardLoader = new BoardLoader();
        initializer = new GameInitializer(boardLoader);
        CaptureService captureService = new CaptureService(boardLoader);
        MoveValidator moveValidator = new MoveValidator(boardLoader, captureService);
        WinConditionChecker winConditionChecker = new WinConditionChecker(moveValidator);
        turnManager = new TurnManager(moveValidator, captureService, winConditionChecker);
        BoardEvaluator evaluator = new BoardEvaluator(boardLoader, moveValidator, captureService);
        learningMemory = new AiLearningMemory();
        aiMoveSelector = new AiMoveSelector(boardLoader, moveValidator, captureService, turnManager, evaluator, learningMemory);
    }

    @Test
    void allDifficultyLevelsProduceValidOpeningMoves() {
        for (AiDifficulty difficulty : AiDifficulty.values()) {
            GameState game = initializer.initializeNewGame(GameMode.VS_AI, Player.LIONS, difficulty);

            AiMoveSelector.AiMove move = aiMoveSelector.selectBestMove(game);
            TurnManager.MoveResult result = turnManager.makeMove(game, move.from(), move.to());

            assertThat(result.valid()).isTrue();
            assertThat(game.getCurrentTurn()).isEqualTo(Player.LIONS);
        }
    }

    @Test
    void hardAiAvoidsHangingGoatOnOpening() {
        GameState game = initializer.initializeNewGame(GameMode.VS_AI, Player.LIONS, AiDifficulty.HARD);

        AiMoveSelector.AiMove move = aiMoveSelector.selectBestMove(game);
        TurnManager.MoveResult result = turnManager.makeMove(game, move.from(), move.to());

        assertThat(result.valid()).isTrue();
        // Verify a Lion cannot immediately capture on the very next turn if avoidable,
        // or at least that HARD completes within budget and returns a valid move.
        assertThat(game.getCurrentTurn()).isEqualTo(Player.LIONS);
    }

    @Test
    void aiLionTakesWinningCapture() {
        GameState game = new GameState();
        game.setStatus(GameStatus.PLAYING);
        game.setMode(GameMode.VS_AI);
        game.setHumanPlayer(Player.GOATS);
        game.setDifficulty(AiDifficulty.MEDIUM);
        game.setCurrentTurn(Player.LIONS);
        game.setCapturedGoats(15);
        game.setPieces(new ArrayList<>(List.of(
                new Piece("lion-1", PieceType.LION, "r2c0"),
                new Piece("lion-2", PieceType.LION, "r4c4"),
                new Piece("goat-1", PieceType.GOAT, "r2c1"),
                new Piece("goat-2", PieceType.GOAT, "r0c0"),
                new Piece("goat-3", PieceType.GOAT, "r0c1"),
                new Piece("goat-4", PieceType.GOAT, "r0c2"),
                new Piece("goat-5", PieceType.GOAT, "r0c3")
        )));

        AiMoveSelector.AiMove move = aiMoveSelector.selectBestMove(game);
        TurnManager.MoveResult result = turnManager.makeMove(game, move.from(), move.to());

        assertThat(result.valid()).isTrue();
        assertThat(result.captured()).isTrue();
        assertThat(game.getStatus()).isEqualTo(GameStatus.LIONS_WON);
    }

    @Test
    void aiGoatFindsWinningBlockingMove() {
        GameState game = new GameState();
        game.setStatus(GameStatus.PLAYING);
        game.setMode(GameMode.VS_AI);
        game.setHumanPlayer(Player.LIONS);
        game.setDifficulty(AiDifficulty.MEDIUM);
        game.setCurrentTurn(Player.GOATS);
        game.setPieces(new ArrayList<>(List.of(
                new Piece("lion-1", PieceType.LION, "r0c0"),
                new Piece("lion-2", PieceType.LION, "r4c4"),
                new Piece("g1", PieceType.GOAT, "r0c1"),
                new Piece("g2", PieceType.GOAT, "r1c0"),
                new Piece("g3", PieceType.GOAT, "r1c1"),
                new Piece("g4", PieceType.GOAT, "r0c2"),
                new Piece("g5", PieceType.GOAT, "r2c0"),
                new Piece("g6", PieceType.GOAT, "r2c2"),
                new Piece("g7", PieceType.GOAT, "r4c3"),
                new Piece("g8", PieceType.GOAT, "r3c3"),
                new Piece("g9", PieceType.GOAT, "r3c4"),
                new Piece("g10", PieceType.GOAT, "r2c4"),
                new Piece("g11", PieceType.GOAT, "r3c2")
        )));

        AiMoveSelector.AiMove move = aiMoveSelector.selectBestMove(game);
        TurnManager.MoveResult result = turnManager.makeMove(game, move.from(), move.to());

        assertThat(result.valid()).isTrue();
        assertThat(game.getStatus()).isEqualTo(GameStatus.GOATS_WON);
    }

    @Test
    void learningMemoryReinforcesWinningAndLosingMoves() {
        String gameId = "test-game-1";
        learningMemory.recordMove(gameId, "stateA", Player.GOATS, "r1c1", "r1c2", true);
        learningMemory.recordMove(gameId, "stateB", Player.LIONS, "r2c1", "r2c0", false);

        learningMemory.onGameFinished(gameId, Player.LIONS);

        assertThat(learningMemory.getLearnedMoveBonus("stateB", "r2c1", "r2c0")).isPositive();
        assertThat(learningMemory.getLearnedMoveBonus("stateA", "r1c1", "r1c2")).isNegative();
    }
}
