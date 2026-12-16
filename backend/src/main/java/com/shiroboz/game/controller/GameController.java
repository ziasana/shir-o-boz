package com.shiroboz.game.controller;

import com.shiroboz.game.board.BoardConfig;
import com.shiroboz.game.engine.TurnManager;
import com.shiroboz.game.model.AiDifficulty;
import com.shiroboz.game.model.GameMode;
import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.Player;
import com.shiroboz.game.service.GameService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api")
public class GameController {
    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping("/board-config")
    public ResponseEntity<BoardConfig> getBoardConfig() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES).cachePublic())
                .body(gameService.getBoardConfig());
    }

    @PostMapping("/games")
    public ResponseEntity<GameState> createNewGame(@RequestBody(required = false) CreateGameRequest request) {
        GameMode mode = request != null && request.mode() != null ? request.mode() : GameMode.TWO_PLAYER;
        Player humanPlayer = request != null ? request.humanPlayer() : null;
        if (mode == GameMode.VS_AI && humanPlayer == null) {
            humanPlayer = Player.GOATS;
        }
        AiDifficulty difficulty = request != null && request.difficulty() != null
                ? request.difficulty()
                : AiDifficulty.MEDIUM;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gameService.createNewGame(mode, humanPlayer, difficulty));
    }

    @GetMapping("/games/{gameId}")
    public GameState getGame(@PathVariable String gameId) {
        return gameService.getGame(gameId);
    }

    @GetMapping("/games/{gameId}/valid-moves")
    public List<String> getValidMoves(@PathVariable String gameId, @RequestParam String from) {
        return gameService.getValidMoves(gameId, from);
    }

    @PostMapping("/games/{gameId}/move")
    public ResponseEntity<TurnManager.MoveResult> makeMove(
            @PathVariable String gameId,
            @RequestBody MoveRequest request) {
        TurnManager.MoveResult result = gameService.makeMove(gameId, request.from(), request.to());
        if (!result.valid()) {
            return ResponseEntity.badRequest().body(result);
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/games/{gameId}/ai-move")
    public ResponseEntity<TurnManager.MoveResult> makeAiMove(@PathVariable String gameId) {
        TurnManager.MoveResult result = gameService.makeAiMove(gameId);
        if (!result.valid()) {
            return ResponseEntity.badRequest().body(result);
        }
        return ResponseEntity.ok(result);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(NoSuchElementException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    public record CreateGameRequest(GameMode mode, Player humanPlayer, AiDifficulty difficulty) {
    }

    public record MoveRequest(String from, String to) {
    }
}
