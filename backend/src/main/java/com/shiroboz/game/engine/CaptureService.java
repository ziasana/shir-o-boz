package com.shiroboz.game.engine;

import com.shiroboz.game.board.Board;
import com.shiroboz.game.board.BoardLoader;
import com.shiroboz.game.model.CaptureLine;
import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.Piece;
import com.shiroboz.game.model.PieceType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class CaptureService {
    private final Board board;

    public CaptureService(BoardLoader boardLoader) {
        this.board = boardLoader.getBoard();
    }

    /**
     * Checks whether a lion at {@code lionPositionId} can jump over a goat at {@code goatPositionId}
     * and land on {@code landingPositionId}.
     */
    public boolean canCapture(GameState game, String lionPositionId, String goatPositionId, String landingPositionId) {
        Optional<CaptureLine> lineOpt = board.findCaptureLine(lionPositionId, landingPositionId);
        if (lineOpt.isEmpty()) {
            return false;
        }
        CaptureLine line = lineOpt.get();
        if (!line.getOver().equals(goatPositionId)) {
            return false;
        }
        boolean hasLion = game.findFirstPieceAt(lionPositionId, PieceType.LION).isPresent();
        boolean hasGoat = game.findFirstPieceAt(goatPositionId, PieceType.GOAT).isPresent();
        boolean landingEmpty = game.isEmpty(landingPositionId);
        return hasLion && hasGoat && landingEmpty;
    }

    public Optional<CaptureLine> findValidCapture(GameState game, String lionPositionId, String landingPositionId) {
        return board.findCaptureLine(lionPositionId, landingPositionId)
                .filter(line -> canCapture(game, lionPositionId, line.getOver(), landingPositionId));
    }

    public List<CaptureLine> getValidCapturesFrom(GameState game, String lionPositionId) {
        return board.getCaptureLinesFrom(lionPositionId).stream()
                .filter(line -> canCapture(game, lionPositionId, line.getOver(), line.getTo()))
                .toList();
    }

    /**
     * Executes a single-goat capture, removing exactly one goat from the jumped position
     * (even if multiple goats are stacked there) and moving the lion to the landing position.
     */
    public String executeCapture(GameState game, String lionPositionId, String landingPositionId) {
        CaptureLine line = findValidCapture(game, lionPositionId, landingPositionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid capture from " + lionPositionId + " to " + landingPositionId));

        Piece lion = game.findFirstPieceAt(lionPositionId, PieceType.LION)
                .orElseThrow(() -> new IllegalStateException("No lion at " + lionPositionId));
        Piece goatToCapture = game.findFirstPieceAt(line.getOver(), PieceType.GOAT)
                .orElseThrow(() -> new IllegalStateException("No goat at " + line.getOver()));

        game.getPieces().remove(goatToCapture);
        lion.setPositionId(landingPositionId);
        game.setCapturedGoats(game.getCapturedGoats() + 1);
        return line.getOver();
    }
}
