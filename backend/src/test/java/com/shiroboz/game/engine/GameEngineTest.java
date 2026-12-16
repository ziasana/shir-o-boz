package com.shiroboz.game.engine;

import com.shiroboz.game.board.BoardLoader;
import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.GameStatus;
import com.shiroboz.game.model.Piece;
import com.shiroboz.game.model.PieceType;
import com.shiroboz.game.model.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GameEngineTest {

    private BoardLoader boardLoader;
    private GameInitializer initializer;
    private CaptureService captureService;
    private MoveValidator moveValidator;
    private WinConditionChecker winConditionChecker;
    private TurnManager turnManager;

    @BeforeEach
    void setUp() {
        boardLoader = new BoardLoader();
        initializer = new GameInitializer(boardLoader);
        captureService = new CaptureService(boardLoader);
        moveValidator = new MoveValidator(boardLoader, captureService);
        winConditionChecker = new WinConditionChecker(moveValidator);
        turnManager = new TurnManager(moveValidator, captureService, winConditionChecker);
    }

    @Test
    void startNewGamePlaces20GoatsAnd2LionsAndGoatsMoveFirst() {
        GameState game = initializer.initializeNewGame();

        assertThat(game.getStatus()).isEqualTo(GameStatus.PLAYING);
        assertThat(game.getCurrentTurn()).isEqualTo(Player.GOATS);
        assertThat(game.getCapturedGoats()).isZero();
        assertThat(game.getWinner()).isNull();
        assertThat(game.getRemainingGoats()).isEqualTo(20);
        assertThat(game.getLions()).hasSize(2);

        // Exactly 5 goats in each starting area
        assertThat(game.getPiecesAt("r1c1")).hasSize(5).allMatch(p -> p.getType() == PieceType.GOAT);
        assertThat(game.getPiecesAt("r1c3")).hasSize(5).allMatch(p -> p.getType() == PieceType.GOAT);
        assertThat(game.getPiecesAt("r3c1")).hasSize(5).allMatch(p -> p.getType() == PieceType.GOAT);
        assertThat(game.getPiecesAt("r3c3")).hasSize(5).allMatch(p -> p.getType() == PieceType.GOAT);

        // Both lions in predefined opposite central positions
        assertThat(game.getLions())
                .extracting(Piece::getPositionId)
                .containsExactlyInAnyOrder("r2c1", "r2c3");
    }

    @Test
    void validGoatMoveFromStackUpdatesBoardAndSwitchesTurn() {
        GameState game = initializer.initializeNewGame();

        TurnManager.MoveResult result = turnManager.makeMove(game, "r1c1", "r1c2");

        assertThat(result.valid()).isTrue();
        assertThat(result.captured()).isFalse();
        assertThat(game.getPiecesAt("r1c1")).hasSize(4);
        assertThat(game.getPiecesAt("r1c2")).hasSize(1);
        assertThat(game.getCurrentTurn()).isEqualTo(Player.LIONS);
    }

    @Test
    void invalidMovesAreRejectedWithoutMutatingStateOrTurn() {
        GameState game = initializer.initializeNewGame();

        // Moving to an occupied stack
        TurnManager.MoveResult occupied = turnManager.makeMove(game, "r1c1", "r1c3");
        assertThat(occupied.valid()).isFalse();
        assertThat(game.getCurrentTurn()).isEqualTo(Player.GOATS);

        // Moving to a non-connected position
        TurnManager.MoveResult disconnected = turnManager.makeMove(game, "r1c1", "r0c3");
        assertThat(disconnected.valid()).isFalse();
        assertThat(game.getCurrentTurn()).isEqualTo(Player.GOATS);

        // Moving a lion during goats' turn
        TurnManager.MoveResult wrongTurn = turnManager.makeMove(game, "r2c1", "r2c0");
        assertThat(wrongTurn.valid()).isFalse();
        assertThat(game.getCurrentTurn()).isEqualTo(Player.GOATS);
    }

    @Test
    void lionCannotMoveToGanjWithoutCapture() {
        GameState game = initializer.initializeNewGame();
        turnManager.makeMove(game, "r1c1", "r0c0"); // Goat moves, now Lions' turn

        TurnManager.MoveResult toGanj = turnManager.makeMove(game, "r2c1", "r2c2");

        assertThat(toGanj.valid()).isFalse();
        assertThat(game.findFirstPieceAt("r2c1", PieceType.LION)).isPresent();
        assertThat(game.getCurrentTurn()).isEqualTo(Player.LIONS);
    }

    @Test
    void lionSingleCaptureOverStackRemovesOnlyOneGoatAndSwitchesTurn() {
        GameState game = initializer.initializeNewGame();
        // Goat moves r1c1 -> r0c0 (4 goats remain at r1c1)
        turnManager.makeMove(game, "r1c1", "r0c0");

        // Lion at r2c1 jumps over r1c1 stack to empty r0c1
        TurnManager.MoveResult capture = turnManager.makeMove(game, "r2c1", "r0c1");

        assertThat(capture.valid()).isTrue();
        assertThat(capture.captured()).isTrue();
        assertThat(capture.capturedAt()).isEqualTo("r1c1");
        assertThat(game.getPiecesAt("r1c1")).hasSize(3);
        assertThat(game.getCapturedGoats()).isEqualTo(1);
        assertThat(game.getRemainingGoats()).isEqualTo(19);
        assertThat(game.findFirstPieceAt("r0c1", PieceType.LION)).isPresent();
        // Double capture is not supported in MVP: turn immediately switches to Goats
        assertThat(game.getCurrentTurn()).isEqualTo(Player.GOATS);
    }

    @Test
    void lionCanLandOnGanjDuringCaptureAndMoveOutAfterwards() {
        GameState game = new GameState();
        game.setStatus(GameStatus.PLAYING);
        game.setCurrentTurn(Player.LIONS);
        game.setPieces(new java.util.ArrayList<>(List.of(
                new Piece("lion-1", PieceType.LION, "r2c0"),
                new Piece("lion-2", PieceType.LION, "r4c4"),
                new Piece("goat-1", PieceType.GOAT, "r2c1"),
                new Piece("goat-2", PieceType.GOAT, "r0c0"),
                new Piece("goat-3", PieceType.GOAT, "r0c1"),
                new Piece("goat-4", PieceType.GOAT, "r0c2"),
                new Piece("goat-5", PieceType.GOAT, "r0c3"),
                new Piece("goat-6", PieceType.GOAT, "r0c4")
        )));

        // Capture over r2c1 onto GANJ (r2c2)
        TurnManager.MoveResult captureToGanj = turnManager.makeMove(game, "r2c0", "r2c2");
        assertThat(captureToGanj.valid()).isTrue();
        assertThat(captureToGanj.captured()).isTrue();
        assertThat(game.findFirstPieceAt("r2c2", PieceType.LION)).isPresent();

        // Goat turn
        turnManager.makeMove(game, "r0c0", "r1c0");

        // Lion moves out of GANJ normally
        TurnManager.MoveResult moveOut = turnManager.makeMove(game, "r2c2", "r2c3");
        assertThat(moveOut.valid()).isTrue();
        assertThat(game.findFirstPieceAt("r2c3", PieceType.LION)).isPresent();
    }

    @Test
    void lionsWinWhenRemainingGoatsFallBelow5() {
        GameState game = new GameState();
        game.setStatus(GameStatus.PLAYING);
        game.setCurrentTurn(Player.LIONS);
        game.setCapturedGoats(15);
        game.setPieces(new java.util.ArrayList<>(List.of(
                new Piece("lion-1", PieceType.LION, "r2c0"),
                new Piece("lion-2", PieceType.LION, "r4c4"),
                new Piece("goat-1", PieceType.GOAT, "r2c1"),
                new Piece("goat-2", PieceType.GOAT, "r0c0"),
                new Piece("goat-3", PieceType.GOAT, "r0c1"),
                new Piece("goat-4", PieceType.GOAT, "r0c2"),
                new Piece("goat-5", PieceType.GOAT, "r0c3")
        )));

        // 5 goats -> capture 1 -> 4 remaining -> Lions win immediately
        TurnManager.MoveResult result = turnManager.makeMove(game, "r2c0", "r2c2");

        assertThat(result.valid()).isTrue();
        assertThat(game.getRemainingGoats()).isEqualTo(4);
        assertThat(game.getStatus()).isEqualTo(GameStatus.LIONS_WON);
        assertThat(game.getWinner()).isEqualTo(Player.LIONS);
    }

    @Test
    void goatsWinWhenBothLionsAreCompletelyBlocked() {
        GameState game = new GameState();
        game.setStatus(GameStatus.PLAYING);
        game.setCurrentTurn(Player.GOATS);
        // Surround lion-1 at r0c0 (neighbors: r0c1, r1c0, r1c1; jumps: r0c2, r2c0, r2c2)
        // Surround lion-2 at r4c4 (neighbors: r4c3, r3c4, r3c3; jumps: r4c2, r2c4, r2c2)
        // Leave r3c4 empty for the final blocking goat move from r3c3 -> r3c4?
        // Better: move goat from r2c3 -> r3c4? Not connected; r2c4 -> r3c4 is connected!
        game.setPieces(new java.util.ArrayList<>(List.of(
                new Piece("lion-1", PieceType.LION, "r0c0"),
                new Piece("lion-2", PieceType.LION, "r4c4"),
                // Block lion-1 neighbors and jump landings
                new Piece("g1", PieceType.GOAT, "r0c1"),
                new Piece("g2", PieceType.GOAT, "r1c0"),
                new Piece("g3", PieceType.GOAT, "r1c1"),
                new Piece("g4", PieceType.GOAT, "r0c2"),
                new Piece("g5", PieceType.GOAT, "r2c0"),
                new Piece("g6", PieceType.GOAT, "r2c2"),
                // Block lion-2 neighbors and jump landings (except r3c4 which will be filled by g12)
                new Piece("g7", PieceType.GOAT, "r4c3"),
                new Piece("g8", PieceType.GOAT, "r3c3"),
                new Piece("g9", PieceType.GOAT, "r4c2"),
                new Piece("g10", PieceType.GOAT, "r2c4"),
                new Piece("g11", PieceType.GOAT, "r2c3")
        )));

        // Move g10 from r2c4 -> r3c4? Wait, that opens r2c4 (jump landing for r4c4 -> r3c4 -> r2c4).
        // Instead move g11 from r2c3 -> r3c4? Not connected. Move a goat at r3c2 -> r3c3? No, r3c3 is occupied.
        // Move a goat from r2c4 is needed to stay at r2c4; use g12 at r3c4's neighbor r2c4? No, use r3c3's neighbor?
        // Actually r3c4 connects to r2c4, r3c3, r4c4. So a goat at r2c4 can stay, and a goat at r3c2 can't reach r3c4.
        // Let's place g12 at r1c4? No, r2c4 is occupied. Place g12 at r4c1? No.
        // Wait: lion-2 is at r4c4, neighbors are r4c3, r3c3, r3c4.
        // If g11 is at r2c3 and g12 is at r3c4? No, we want the goat move itself to complete the block:
        // Move g11 from r3c2 -> r4c3? No, r3c2 -> r4c2 is connected! Let's leave r4c2 empty (r4c4->r4c3->r4c2) and move g11 from r3c2 -> r4c2!
        game.getPieces().removeIf(p -> p.getId().equals("g9") || p.getId().equals("g11"));
        game.getPieces().add(new Piece("g9", PieceType.GOAT, "r3c4"));
        game.getPieces().add(new Piece("g11", PieceType.GOAT, "r3c2"));

        TurnManager.MoveResult blockingMove = turnManager.makeMove(game, "r3c2", "r4c2");

        assertThat(blockingMove.valid()).isTrue();
        assertThat(game.getStatus()).isEqualTo(GameStatus.GOATS_WON);
        assertThat(game.getWinner()).isEqualTo(Player.GOATS);
    }

    @Test
    void goatsDoNotWinWhenOneLionIsBlockedAndOtherHasNormalMove() {
        GameState game = new GameState();
        game.setStatus(GameStatus.PLAYING);
        game.setCurrentTurn(Player.GOATS);
        game.setPieces(new java.util.ArrayList<>(List.of(
                new Piece("lion-1", PieceType.LION, "r0c0"),
                new Piece("lion-2", PieceType.LION, "r4c4"),
                // Block lion-1 completely
                new Piece("g1", PieceType.GOAT, "r0c1"),
                new Piece("g2", PieceType.GOAT, "r1c0"),
                new Piece("g3", PieceType.GOAT, "r1c1"),
                new Piece("g4", PieceType.GOAT, "r0c2"),
                new Piece("g5", PieceType.GOAT, "r2c0"),
                new Piece("g6", PieceType.GOAT, "r2c2"),
                // Leave r4c3 open for lion-2
                new Piece("g7", PieceType.GOAT, "r3c3"),
                new Piece("g8", PieceType.GOAT, "r3c4"),
                new Piece("g9", PieceType.GOAT, "r2c3")
        )));

        TurnManager.MoveResult result = turnManager.makeMove(game, "r2c3", "r2c4");

        assertThat(result.valid()).isTrue();
        assertThat(game.getStatus()).isEqualTo(GameStatus.PLAYING);
        assertThat(game.getWinner()).isNull();
    }

    @Test
    void goatsDoNotWinWhenOneLionStillHasCaptureMove() {
        GameState game = new GameState();
        game.setStatus(GameStatus.PLAYING);
        game.setCurrentTurn(Player.GOATS);
        game.setPieces(new java.util.ArrayList<>(List.of(
                new Piece("lion-1", PieceType.LION, "r0c0"),
                new Piece("lion-2", PieceType.LION, "r4c4"),
                // Block lion-1 completely
                new Piece("g1", PieceType.GOAT, "r0c1"),
                new Piece("g2", PieceType.GOAT, "r1c0"),
                new Piece("g3", PieceType.GOAT, "r1c1"),
                new Piece("g4", PieceType.GOAT, "r0c2"),
                new Piece("g5", PieceType.GOAT, "r2c0"),
                new Piece("g6", PieceType.GOAT, "r2c2"),
                // Surround lion-2's neighbors, but leave r4c2 empty for capture over r4c3
                new Piece("g7", PieceType.GOAT, "r4c3"),
                new Piece("g8", PieceType.GOAT, "r3c3"),
                new Piece("g9", PieceType.GOAT, "r3c4"),
                new Piece("g10", PieceType.GOAT, "r1c4")
        )));

        TurnManager.MoveResult result = turnManager.makeMove(game, "r1c4", "r2c4");

        assertThat(result.valid()).isTrue();
        assertThat(game.getStatus()).isEqualTo(GameStatus.PLAYING);
        assertThat(game.getWinner()).isNull();
    }
}
