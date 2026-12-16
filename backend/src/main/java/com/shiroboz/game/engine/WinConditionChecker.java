package com.shiroboz.game.engine;

import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.Piece;
import com.shiroboz.game.model.Player;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class WinConditionChecker {
    private static final int MIN_GOATS_TO_CONTINUE = 5;

    private final MoveValidator moveValidator;

    public WinConditionChecker(MoveValidator moveValidator) {
        this.moveValidator = moveValidator;
    }

    public Optional<Player> checkWinner(GameState game) {
        if (game.getRemainingGoats() < MIN_GOATS_TO_CONTINUE) {
            return Optional.of(Player.LIONS);
        }
        if (areBothLionsBlocked(game)) {
            return Optional.of(Player.GOATS);
        }
        return Optional.empty();
    }

    public boolean areBothLionsBlocked(GameState game) {
        List<Piece> lions = game.getLions();
        if (lions.size() < 2) {
            return false;
        }
        return lions.stream()
                .noneMatch(lion -> moveValidator.hasAnyLionMove(game, lion.getPositionId()));
    }
}
