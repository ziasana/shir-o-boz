package com.shiroboz.game.engine;

import com.shiroboz.game.board.BoardConfig;
import com.shiroboz.game.board.BoardLoader;
import com.shiroboz.game.model.AiDifficulty;
import com.shiroboz.game.model.GameMode;
import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.GameStatus;
import com.shiroboz.game.model.Piece;
import com.shiroboz.game.model.PieceType;
import com.shiroboz.game.model.Player;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class GameInitializer {
    private final BoardConfig boardConfig;

    public GameInitializer(BoardLoader boardLoader) {
        this.boardConfig = boardLoader.getBoardConfig();
    }

    public GameState initializeNewGame() {
        return initializeNewGame(GameMode.TWO_PLAYER, null, AiDifficulty.MEDIUM);
    }

    public GameState initializeNewGame(GameMode mode, Player humanPlayer, AiDifficulty difficulty) {
        GameState game = new GameState();
        game.setGameId(UUID.randomUUID().toString());
        setupGoats(game);
        setupLions(game);
        game.setCurrentTurn(Player.GOATS);
        game.setStatus(GameStatus.PLAYING);
        game.setMode(mode != null ? mode : GameMode.TWO_PLAYER);
        game.setHumanPlayer(humanPlayer);
        game.setDifficulty(difficulty != null ? difficulty : AiDifficulty.MEDIUM);
        game.setCapturedGoats(0);
        game.setWinner(null);
        return game;
    }

    private void setupGoats(GameState game) {
        int goatIndex = 1;
        for (BoardConfig.GoatGroup group : boardConfig.getInitialSetup().getGoats().getGroups()) {
            List<String> positions = group.getPositions();
            if (positions == null || positions.isEmpty()) {
                throw new IllegalStateException("Goat group " + group.getArea() + " has no starting positions");
            }
            for (int i = 0; i < group.getCount(); i++) {
                String posId = positions.size() == 1 ? positions.get(0) : positions.get(i);
                game.getPieces().add(new Piece("goat-" + goatIndex++, PieceType.GOAT, posId));
            }
        }
    }

    private void setupLions(GameState game) {
        int lionIndex = 1;
        for (String posId : boardConfig.getInitialSetup().getLions().getPositions()) {
            game.getPieces().add(new Piece("lion-" + lionIndex++, PieceType.LION, posId));
        }
    }
}
