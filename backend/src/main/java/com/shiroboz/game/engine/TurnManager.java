package com.shiroboz.game.engine;

import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.GameStatus;
import com.shiroboz.game.model.Piece;
import com.shiroboz.game.model.PieceType;
import com.shiroboz.game.model.Player;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class TurnManager {
    private final MoveValidator moveValidator;
    private final CaptureService captureService;
    private final WinConditionChecker winConditionChecker;

    public TurnManager(
            MoveValidator moveValidator,
            CaptureService captureService,
            WinConditionChecker winConditionChecker) {
        this.moveValidator = moveValidator;
        this.captureService = captureService;
        this.winConditionChecker = winConditionChecker;
    }

    public MoveResult makeMove(GameState game, String from, String to) {
        if (game.getStatus() != GameStatus.PLAYING) {
            return MoveResult.rejected("Game is not in PLAYING state", game);
        }

        boolean captured = false;
        String capturedAt = null;

        if (game.getCurrentTurn() == Player.GOATS) {
            if (!moveValidator.isValidGoatMove(game, from, to)) {
                return MoveResult.rejected("Invalid goat move from " + from + " to " + to, game);
            }
            Piece goat = game.findFirstPieceAt(from, PieceType.GOAT)
                    .orElseThrow(() -> new IllegalStateException("No goat at " + from));
            goat.setPositionId(to);
        } else {
            if (!moveValidator.isValidLionMove(game, from, to)) {
                return MoveResult.rejected("Invalid lion move from " + from + " to " + to, game);
            }
            if (captureService.findValidCapture(game, from, to).isPresent()) {
                capturedAt = captureService.executeCapture(game, from, to);
                captured = true;
            } else {
                Piece lion = game.findFirstPieceAt(from, PieceType.LION)
                        .orElseThrow(() -> new IllegalStateException("No lion at " + from));
                lion.setPositionId(to);
            }
        }

        Optional<Player> winnerOpt = winConditionChecker.checkWinner(game);
        if (winnerOpt.isPresent()) {
            Player winner = winnerOpt.get();
            game.setWinner(winner);
            game.setStatus(winner == Player.GOATS ? GameStatus.GOATS_WON : GameStatus.LIONS_WON);
        } else {
            game.setCurrentTurn(game.getCurrentTurn() == Player.GOATS ? Player.LIONS : Player.GOATS);
        }

        return MoveResult.accepted(captured, capturedAt, game);
    }

    public record MoveResult(
            boolean valid,
            boolean captured,
            String capturedAt,
            String message,
            GameState gameState) {

        public static MoveResult accepted(boolean captured, String capturedAt, GameState gameState) {
            return new MoveResult(true, captured, capturedAt, captured ? "Goat captured" : "Move accepted", gameState);
        }

        public static MoveResult rejected(String message, GameState gameState) {
            return new MoveResult(false, false, null, message, gameState);
        }
    }
}
