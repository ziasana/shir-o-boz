package com.shiroboz.game.engine.ai;

import com.shiroboz.game.board.Board;
import com.shiroboz.game.board.BoardLoader;
import com.shiroboz.game.engine.CaptureService;
import com.shiroboz.game.engine.MoveValidator;
import com.shiroboz.game.model.CaptureLine;
import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.GameStatus;
import com.shiroboz.game.model.Piece;
import com.shiroboz.game.model.PieceType;
import com.shiroboz.game.model.Player;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Heuristic board evaluator for Shir-o-Boz.
 * Positive scores favor GOATS; negative scores favor LIONS.
 */
@Component
public class BoardEvaluator {
    private static final int WIN_SCORE = 100_000;

    private final Board board;
    private final MoveValidator moveValidator;
    private final CaptureService captureService;

    public BoardEvaluator(
            BoardLoader boardLoader,
            MoveValidator moveValidator,
            CaptureService captureService) {
        this.board = boardLoader.getBoard();
        this.moveValidator = moveValidator;
        this.captureService = captureService;
    }

    /**
     * Beginner evaluation used by EASY mode: only considers terminal wins and captured goats.
     */
    public int evaluateSimple(GameState game, int depthRemaining) {
        if (game.getStatus() == GameStatus.GOATS_WON) {
            return WIN_SCORE + depthRemaining * 100;
        }
        if (game.getStatus() == GameStatus.LIONS_WON) {
            return -WIN_SCORE - depthRemaining * 100;
        }
        return -game.getCapturedGoats() * 450;
    }

    public int evaluate(GameState game, int depthRemaining) {
        return evaluate(game, depthRemaining, false);
    }

    public int evaluate(GameState game, int depthRemaining, boolean strategic) {
        if (game.getStatus() == GameStatus.GOATS_WON) {
            return WIN_SCORE + depthRemaining * 100;
        }
        if (game.getStatus() == GameStatus.LIONS_WON) {
            return -WIN_SCORE - depthRemaining * 100;
        }

        int score = 0;

        // 1. Captured goats heavily favor Lions
        score -= game.getCapturedGoats() * 450;

        // 2. Evaluate Lion mobility, trapping, centrality, and capture threats
        Set<String> threatenedGoatPositions = new HashSet<>();
        for (Piece lion : game.getLions()) {
            String pos = lion.getPositionId();
            int normalMoves = (int) board.getNeighbors(pos).stream()
                    .filter(n -> moveValidator.isValidLionNormalMove(game, pos, n))
                    .count();

            List<CaptureLine> captures = captureService.getValidCapturesFrom(game, pos);
            int totalMoves = normalMoves + captures.size();

            score -= totalMoves * (strategic ? 42 : 35);
            if (totalMoves == 0) {
                score += strategic ? 450 : 350;
            } else if (totalMoves == 1) {
                score += strategic ? 180 : 140;
            }

            // Centrality / high-degree intersections give lions more escape routes
            int degree = board.getNeighbors(pos).size();
            score -= degree * (strategic ? 10 : 6);

            int captureThreatWeight = game.getCurrentTurn() == Player.LIONS ? 210 : 115;
            score -= captures.size() * captureThreatWeight;
            if (strategic && captures.size() >= 2) {
                // Fork bonus: lion threatens multiple goats at once
                score -= 95;
            }

            if (strategic) {
                int twoStepReach = countTwoStepReachableNodes(game, pos);
                score -= twoStepReach * 12;
                if (twoStepReach <= 2) {
                    score += 120;
                }
            }

            for (CaptureLine line : captures) {
                threatenedGoatPositions.add(line.getOver());
            }
        }

        // 3. Penalize goats left exposed to immediate lion jumps
        score -= threatenedGoatPositions.size() * (strategic ? 100 : 85);

        // 4. Strategic positional features for HARD mode
        if (strategic) {
            Set<String> goatPositions = new HashSet<>();
            for (Piece piece : game.getPieces()) {
                if (piece.getType() == PieceType.GOAT) {
                    goatPositions.add(piece.getPositionId());
                }
            }

            // Reward connected goat walls (mutual support) and control of 8-way junctions
            int connectedSupport = 0;
            for (String gPos : goatPositions) {
                for (String neighbor : board.getNeighbors(gPos)) {
                    if (goatPositions.contains(neighbor)) {
                        connectedSupport++;
                    }
                }
                if (board.getNeighbors(gPos).size() >= 8) {
                    score += 12;
                }
            }
            score += connectedSupport * 5;
        }

        return score;
    }

    private int countTwoStepReachableNodes(GameState game, String startPos) {
        Set<String> visited = new HashSet<>();
        visited.add(startPos);
        List<String> frontier = new java.util.ArrayList<>();

        for (String n : board.getNeighbors(startPos)) {
            if (!board.isTreasure(n) && game.isEmpty(n) && visited.add(n)) {
                frontier.add(n);
            }
        }
        for (String mid : frontier) {
            for (String n2 : board.getNeighbors(mid)) {
                if (!board.isTreasure(n2) && game.isEmpty(n2)) {
                    visited.add(n2);
                }
            }
        }
        return visited.size() - 1;
    }
}
