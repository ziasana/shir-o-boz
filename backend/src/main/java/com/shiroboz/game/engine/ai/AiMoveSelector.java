package com.shiroboz.game.engine.ai;

import com.shiroboz.game.board.Board;
import com.shiroboz.game.board.BoardLoader;
import com.shiroboz.game.engine.CaptureService;
import com.shiroboz.game.engine.MoveValidator;
import com.shiroboz.game.engine.TurnManager;
import com.shiroboz.game.model.AiDifficulty;
import com.shiroboz.game.model.CaptureLine;
import com.shiroboz.game.model.GameState;
import com.shiroboz.game.model.GameStatus;
import com.shiroboz.game.model.Piece;
import com.shiroboz.game.model.PieceType;
import com.shiroboz.game.model.Player;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class AiMoveSelector {
    private static final long MEDIUM_TIME_BUDGET_NANOS = 500_000_000L;
    private static final long HARD_TIME_BUDGET_NANOS = 1_200_000_000L; // 1.2s cap
    private static final int REPETITION_PENALTY = 90;

    private final Board board;
    private final MoveValidator moveValidator;
    private final CaptureService captureService;
    private final TurnManager turnManager;
    private final BoardEvaluator evaluator;
    private final AiLearningMemory learningMemory;

    public AiMoveSelector(
            BoardLoader boardLoader,
            MoveValidator moveValidator,
            CaptureService captureService,
            TurnManager turnManager,
            BoardEvaluator evaluator,
            AiLearningMemory learningMemory) {
        this.board = boardLoader.getBoard();
        this.moveValidator = moveValidator;
        this.captureService = captureService;
        this.turnManager = turnManager;
        this.evaluator = evaluator;
        this.learningMemory = learningMemory;
    }

    public AiMove selectBestMove(GameState game) {
        if (game.getStatus() != GameStatus.PLAYING) {
            throw new IllegalStateException("Cannot select AI move when game is not PLAYING");
        }

        AiDifficulty difficulty = game.getDifficulty() != null ? game.getDifficulty() : AiDifficulty.MEDIUM;
        return switch (difficulty) {
            case EASY -> selectEasyMove(game);
            case MEDIUM -> selectMediumMove(game, difficulty.getSearchDepth());
            case HARD -> selectHardMove(game, difficulty.getSearchDepth());
        };
    }

    private AiMove selectEasyMove(GameState game) {
        List<AiMove> legalMoves = generateOrderedMoves(game, null);
        if (legalMoves.isEmpty()) {
            throw new IllegalStateException("No legal moves available for " + game.getCurrentTurn());
        }

        boolean maximizing = game.getCurrentTurn() == Player.GOATS;
        List<ScoredMove> scored = new ArrayList<>(legalMoves.size());

        for (AiMove move : legalMoves) {
            GameState next = game.deepCopy();
            turnManager.makeMove(next, move.from(), move.to());
            if ((maximizing && next.getStatus() == GameStatus.GOATS_WON)
                    || (!maximizing && next.getStatus() == GameStatus.LIONS_WON)) {
                return move;
            }
            int score = evaluator.evaluateSimple(next, 0);
            scored.add(new ScoredMove(move, score));
        }

        scored.sort(maximizing
                ? Comparator.comparingInt(ScoredMove::score).reversed()
                : Comparator.comparingInt(ScoredMove::score));

        ThreadLocalRandom rng = ThreadLocalRandom.current();
        if (rng.nextDouble() < 0.35) {
            return legalMoves.get(rng.nextInt(legalMoves.size()));
        }

        int poolSize = Math.min(3, scored.size());
        return scored.get(rng.nextInt(poolSize)).move();
    }

    private AiMove selectMediumMove(GameState game, int maxDepth) {
        long deadline = System.nanoTime() + MEDIUM_TIME_BUDGET_NANOS;
        List<AiMove> legalMoves = generateOrderedMoves(game, null);
        if (legalMoves.isEmpty()) {
            throw new IllegalStateException("No legal moves available for " + game.getCurrentTurn());
        }

        String rootKey = buildStateKey(game);
        Set<String> recent = new HashSet<>(game.getRecentStateKeys());
        Map<String, TranspositionEntry> tt = new HashMap<>();
        boolean maximizing = game.getCurrentTurn() == Player.GOATS;
        List<ScoredMove> scored = new ArrayList<>(legalMoves.size());
        int bestScore = maximizing ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        int alpha = Integer.MIN_VALUE;
        int beta = Integer.MAX_VALUE;

        for (AiMove move : legalMoves) {
            if (!scored.isEmpty() && System.nanoTime() >= deadline) {
                break;
            }
            GameState next = game.deepCopy();
            turnManager.makeMove(next, move.from(), move.to());
            int score = minimax(next, maxDepth - 1, alpha, beta, false, tt, deadline);
            score += computeRootAdjustment(rootKey, next, move, maximizing, recent);
            scored.add(new ScoredMove(move, score));

            if (maximizing) {
                bestScore = Math.max(bestScore, score);
                alpha = Math.max(alpha, bestScore);
            } else {
                bestScore = Math.min(bestScore, score);
                beta = Math.min(beta, bestScore);
            }
        }

        final int threshold = 12;
        final int targetBest = bestScore;
        List<AiMove> nearBest = scored.stream()
                .filter(sm -> Math.abs(sm.score() - targetBest) <= threshold)
                .map(ScoredMove::move)
                .toList();

        return nearBest.get(ThreadLocalRandom.current().nextInt(nearBest.size()));
    }

    private AiMove selectHardMove(GameState game, int maxDepth) {
        List<AiMove> legalMoves = generateOrderedMoves(game, null);
        if (legalMoves.isEmpty()) {
            throw new IllegalStateException("No legal moves available for " + game.getCurrentTurn());
        }

        long deadline = System.nanoTime() + HARD_TIME_BUDGET_NANOS;
        Map<String, TranspositionEntry> tt = new HashMap<>();
        String rootKey = buildStateKey(game);
        Set<String> recent = new HashSet<>(game.getRecentStateKeys());
        AiMove bestMoveOverall = legalMoves.get(0);
        boolean maximizing = game.getCurrentTurn() == Player.GOATS;

        for (int depth = 2; depth <= maxDepth; depth++) {
            if (System.nanoTime() > deadline) {
                break;
            }

            AiMove iterationBest = bestMoveOverall;
            int bestScore = maximizing ? Integer.MIN_VALUE : Integer.MAX_VALUE;
            int alpha = Integer.MIN_VALUE;
            int beta = Integer.MAX_VALUE;
            boolean completed = true;

            List<AiMove> orderedMoves = generateOrderedMoves(game, bestMoveOverall);
            for (AiMove move : orderedMoves) {
                if (System.nanoTime() > deadline) {
                    completed = false;
                    break;
                }
                GameState next = game.deepCopy();
                turnManager.makeMove(next, move.from(), move.to());
                int score = minimax(next, depth - 1, alpha, beta, true, tt, deadline);
                score += computeRootAdjustment(rootKey, next, move, maximizing, recent);

                if (maximizing) {
                    if (score > bestScore) {
                        bestScore = score;
                        iterationBest = move;
                    }
                    alpha = Math.max(alpha, bestScore);
                } else {
                    if (score < bestScore) {
                        bestScore = score;
                        iterationBest = move;
                    }
                    beta = Math.min(beta, bestScore);
                }
            }

            if (completed) {
                bestMoveOverall = iterationBest;
                if (Math.abs(bestScore) >= 90_000) {
                    break;
                }
            }
        }

        return bestMoveOverall;
    }

    private int computeRootAdjustment(
            String rootKey,
            GameState next,
            AiMove move,
            boolean maximizing,
            Set<String> recentStateKeys) {
        int learned = learningMemory.getLearnedMoveBonus(rootKey, move.from(), move.to());
        int adjustment = maximizing ? learned : -learned;

        String nextKey = buildStateKey(next);
        if (recentStateKeys.contains(nextKey)) {
            adjustment += maximizing ? -REPETITION_PENALTY : REPETITION_PENALTY;
        }
        return adjustment;
    }

    private int minimax(
            GameState state,
            int depth,
            int alpha,
            int beta,
            boolean strategic,
            Map<String, TranspositionEntry> tt,
            long deadlineNanos) {
        if (state.getStatus() != GameStatus.PLAYING || System.nanoTime() > deadlineNanos) {
            return evaluator.evaluate(state, depth, strategic);
        }

        if (depth <= 0) {
            return quiescenceCaptureEval(state, strategic);
        }

        String stateKey = tt != null ? buildStateKey(state) : null;
        AiMove ttBestMove = null;
        int origAlpha = alpha;
        int origBeta = beta;

        if (tt != null) {
            TranspositionEntry entry = tt.get(stateKey);
            if (entry != null && entry.depth() >= depth) {
                if (entry.flag() == BoundFlag.EXACT) {
                    return entry.score();
                } else if (entry.flag() == BoundFlag.LOWER) {
                    alpha = Math.max(alpha, entry.score());
                } else if (entry.flag() == BoundFlag.UPPER) {
                    beta = Math.min(beta, entry.score());
                }
                if (alpha >= beta) {
                    return entry.score();
                }
            }
            if (entry != null) {
                ttBestMove = entry.bestMove();
            }
        }

        List<AiMove> moves = generateOrderedMoves(state, ttBestMove);
        if (moves.isEmpty()) {
            return evaluator.evaluate(state, depth, strategic);
        }

        boolean maximizing = state.getCurrentTurn() == Player.GOATS;
        AiMove bestMove = moves.get(0);
        int bestEval = maximizing ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        boolean searchedMove = false;

        for (AiMove move : moves) {
            if (System.nanoTime() > deadlineNanos) {
                break;
            }
            GameState next = state.deepCopy();
            turnManager.makeMove(next, move.from(), move.to());
            int eval = minimax(next, depth - 1, alpha, beta, strategic, tt, deadlineNanos);
            searchedMove = true;

            if (maximizing) {
                if (eval > bestEval) {
                    bestEval = eval;
                    bestMove = move;
                }
                alpha = Math.max(alpha, eval);
            } else {
                if (eval < bestEval) {
                    bestEval = eval;
                    bestMove = move;
                }
                beta = Math.min(beta, eval);
            }
            if (beta <= alpha) {
                break;
            }
        }

        if (!searchedMove) {
            return evaluator.evaluate(state, depth, strategic);
        }

        if (tt != null && System.nanoTime() <= deadlineNanos) {
            BoundFlag flag = bestEval <= origAlpha
                    ? BoundFlag.UPPER
                    : (bestEval >= origBeta ? BoundFlag.LOWER : BoundFlag.EXACT);
            tt.put(stateKey, new TranspositionEntry(depth, bestEval, flag, bestMove));
        }

        return bestEval;
    }

    /**
     * 1-ply quiescence check: if it is LIONS' turn at leaf depth and a capture exists,
     * evaluate the best immediate capture so the AI does not overlook horizon captures.
     */
    private int quiescenceCaptureEval(GameState state, boolean strategic) {
        int standPat = evaluator.evaluate(state, 0, strategic);
        if (state.getCurrentTurn() != Player.LIONS) {
            return standPat;
        }

        int best = standPat;
        for (Piece lion : state.getLions()) {
            String from = lion.getPositionId();
            for (CaptureLine line : captureService.getValidCapturesFrom(state, from)) {
                GameState next = state.deepCopy();
                turnManager.makeMove(next, from, line.getTo());
                int score = evaluator.evaluate(next, 0, strategic);
                best = Math.min(best, score);
            }
        }
        return best;
    }

    private List<AiMove> generateOrderedMoves(GameState game, AiMove priorityMove) {
        List<AiMove> moves = new ArrayList<>();
        Player turn = game.getCurrentTurn();
        boolean predictingHuman = game.getHumanPlayer() == turn;

        if (turn == Player.GOATS) {
            Set<String> seenFromPositions = new HashSet<>();
            Set<String> lionNeighbors = new HashSet<>();
            for (Piece lion : game.getLions()) {
                lionNeighbors.addAll(board.getNeighbors(lion.getPositionId()));
            }

            List<AiMove> blockingMoves = new ArrayList<>();
            List<AiMove> otherMoves = new ArrayList<>();

            for (Piece piece : game.getPieces()) {
                if (piece.getType() != PieceType.GOAT) continue;
                String from = piece.getPositionId();
                if (!seenFromPositions.add(from)) continue;

                for (String to : board.getNeighbors(from)) {
                    if (moveValidator.isValidGoatMove(game, from, to)) {
                        AiMove move = new AiMove(from, to);
                        if (lionNeighbors.contains(to)) {
                            blockingMoves.add(move);
                        } else {
                            otherMoves.add(move);
                        }
                    }
                }
            }
            if (predictingHuman) {
                otherMoves.sort(Comparator.comparingInt(
                        (AiMove m) -> learningMemory.getHumanTendencyScore(Player.GOATS, m.to())).reversed());
            }
            moves.addAll(blockingMoves);
            moves.addAll(otherMoves);
        } else {
            for (Piece lion : game.getLions()) {
                String from = lion.getPositionId();
                for (CaptureLine line : captureService.getValidCapturesFrom(game, from)) {
                    moves.add(new AiMove(from, line.getTo()));
                }
            }
            List<AiMove> normalMoves = new ArrayList<>();
            for (Piece lion : game.getLions()) {
                String from = lion.getPositionId();
                for (String to : board.getNeighbors(from)) {
                    if (moveValidator.isValidLionNormalMove(game, from, to)) {
                        normalMoves.add(new AiMove(from, to));
                    }
                }
            }
            if (predictingHuman) {
                normalMoves.sort(Comparator.comparingInt(
                        (AiMove m) -> learningMemory.getHumanTendencyScore(Player.LIONS, m.to())).reversed());
            }
            moves.addAll(normalMoves);
        }

        if (priorityMove != null) {
            int idx = moves.indexOf(priorityMove);
            if (idx > 0) {
                moves.remove(idx);
                moves.add(0, priorityMove);
            }
        }

        return moves;
    }

    public String buildStateKey(GameState state) {
        Map<String, Integer> counts = new TreeMap<>();
        for (Piece p : state.getPieces()) {
            String token = p.getPositionId() + ":" + (p.getType() == PieceType.LION ? "L" : "G");
            counts.merge(token, 1, Integer::sum);
        }
        StringBuilder sb = new StringBuilder();
        sb.append(state.getCurrentTurn().name())
                .append('|')
                .append(state.getCapturedGoats())
                .append('|');
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            sb.append(entry.getKey()).append(entry.getValue()).append(';');
        }
        return sb.toString();
    }

    public record AiMove(String from, String to) {
    }

    private record ScoredMove(AiMove move, int score) {
    }

    private enum BoundFlag {
        EXACT,
        LOWER,
        UPPER
    }

    private record TranspositionEntry(int depth, int score, BoundFlag flag, AiMove bestMove) {
    }
}
