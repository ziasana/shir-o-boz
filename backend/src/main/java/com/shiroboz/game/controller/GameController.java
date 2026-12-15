package com.shiroboz.game.controller;

import com.shiroboz.game.board.BoardConfig;
import com.shiroboz.game.engine.TurnManager;
import com.shiroboz.game.model.GameState;
import com.shiroboz.game.service.GameService;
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

@RestController
@RequestMapping("/api")
public class GameController {
    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping("/board-config")
    public BoardConfig getBoardConfig() {
        return gameService.getBoardConfig();
    }

    @PostMapping("/games")
    public ResponseEntity<GameState> createNewGame() {
        return ResponseEntity.status(HttpStatus.CREATED).body(gameService.createNewGame());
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

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(NoSuchElementException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    public record MoveRequest(String from, String to) {
    }
}
