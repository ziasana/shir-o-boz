package com.shiroboz.game.engine;

import com.shiroboz.game.board.Board;
import com.shiroboz.game.board.BoardLoader;
import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.GameStatus;
import com.shiroboz.game.model.PieceType;
import com.shiroboz.game.model.Player;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class MoveValidator {
    private final Board board;
    private final CaptureService captureService;

    public MoveValidator(BoardLoader boardLoader, CaptureService captureService) {
        this.board = boardLoader.getBoard();
        this.captureService = captureService;
    }

    public boolean isValidGoatMove(GameState game, String from, String to) {
        if (game.getStatus() != GameStatus.PLAYING || game.getCurrentTurn() != Player.GOATS) {
            return false;
        }
        return canGoatMoveIgnoringTurn(game, from, to);
    }

    public boolean canGoatMoveIgnoringTurn(GameState game, String from, String to) {
        if (!board.hasPosition(from) || !board.hasPosition(to)) {
            return false;
        }
        if (game.findFirstPieceAt(from, PieceType.GOAT).isEmpty()) {
            return false;
        }
        return board.isConnected(from, to) && game.isEmpty(to);
    }

    public boolean isValidLionMove(GameState game, String from, String to) {
        if (game.getStatus() != GameStatus.PLAYING || game.getCurrentTurn() != Player.LIONS) {
            return false;
        }
        return isValidLionNormalMove(game, from, to)
                || captureService.findValidCapture(game, from, to).isPresent();
    }

    public boolean isValidLionNormalMove(GameState game, String from, String to) {
        if (!board.hasPosition(from) || !board.hasPosition(to)) {
            return false;
        }
        if (game.findFirstPieceAt(from, PieceType.LION).isEmpty()) {
            return false;
        }
        if (board.isTreasure(to)) {
            return false;
        }
        return board.isConnected(from, to) && game.isEmpty(to);
    }

    public boolean hasAnyLionMove(GameState game, String lionPositionId) {
        boolean hasNormal = board.getNeighbors(lionPositionId).stream()
                .anyMatch(neighbor -> isValidLionNormalMove(game, lionPositionId, neighbor));
        if (hasNormal) {
            return true;
        }
        return !captureService.getValidCapturesFrom(game, lionPositionId).isEmpty();
    }

    public List<String> getValidDestinations(GameState game, String from) {
        List<String> destinations = new ArrayList<>();
        if (game.getStatus() != GameStatus.PLAYING || !board.hasPosition(from)) {
            return destinations;
        }

        if (game.getCurrentTurn() == Player.GOATS) {
            for (String neighbor : board.getNeighbors(from)) {
                if (isValidGoatMove(game, from, neighbor)) {
                    destinations.add(neighbor);
                }
            }
        } else if (game.getCurrentTurn() == Player.LIONS) {
            for (String neighbor : board.getNeighbors(from)) {
                if (isValidLionNormalMove(game, from, neighbor)) {
                    destinations.add(neighbor);
                }
            }
            captureService.getValidCapturesFrom(game, from)
                    .forEach(line -> destinations.add(line.getTo()));
        }
        return destinations;
    }
}
