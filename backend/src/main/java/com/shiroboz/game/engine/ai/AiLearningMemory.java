package com.shiroboz.game.engine.ai;

import com.shiroboz.game.model.Player;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Adaptive learning memory that records move trajectories, reinforces winning
 * state-action pairs across games, and tracks human move tendencies.
 */
@Component
public class AiLearningMemory {
    private static final double DISCOUNT_FACTOR = 0.92;
    private static final int MAX_EXPERIENCE_BONUS = 120;

    private final Map<String, List<PlayedMove>> gameTrajectories = new ConcurrentHashMap<>();
    private final Map<String, MoveStats> stateActionStats = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> humanDestinationFrequency = new ConcurrentHashMap<>();

    public void recordMove(String gameId, String stateKey, Player player, String from, String to, boolean isHuman) {
        if (gameId == null || stateKey == null) {
            return;
        }
        gameTrajectories
                .computeIfAbsent(gameId, k -> new ArrayList<>())
                .add(new PlayedMove(stateKey, player, from, to));

        if (isHuman) {
            String key = player.name() + ":" + to;
            humanDestinationFrequency
                    .computeIfAbsent(key, k -> new AtomicInteger(0))
                    .incrementAndGet();
        }
    }

    /**
     * Backpropagates the game outcome to all state-action pairs played in that game.
     */
    public void onGameFinished(String gameId, Player winner) {
        if (gameId == null || winner == null) {
            return;
        }
        List<PlayedMove> trajectory = gameTrajectories.remove(gameId);
        if (trajectory == null || trajectory.isEmpty()) {
            return;
        }

        int total = trajectory.size();
        for (int i = 0; i < total; i++) {
            PlayedMove pm = trajectory.get(i);
            int stepsFromEnd = total - 1 - i;
            double weight = Math.pow(DISCOUNT_FACTOR, stepsFromEnd);
            double delta = (pm.player() == winner) ? weight : -0.8 * weight;

            String key = stateActionKey(pm.stateKey(), pm.from(), pm.to());
            stateActionStats
                    .computeIfAbsent(key, k -> new MoveStats())
                    .update(delta);
        }
    }

    /**
     * Returns a learned score adjustment in [-120, +120] for the given state and move.
     * Positive means this move historically led to wins for the side making it.
     */
    public int getLearnedMoveBonus(String stateKey, String from, String to) {
        MoveStats stats = stateActionStats.get(stateActionKey(stateKey, from, to));
        if (stats == null) {
            return 0;
        }
        double avg = stats.averageReward();
        int scaled = (int) Math.round(avg * 90.0);
        return Math.max(-MAX_EXPERIENCE_BONUS, Math.min(MAX_EXPERIENCE_BONUS, scaled));
    }

    /**
     * Returns how often the human player has targeted {@code to} as {@code player},
     * used to prioritize likely human responses during lookahead search.
     */
    public int getHumanTendencyScore(Player player, String to) {
        AtomicInteger count = humanDestinationFrequency.get(player.name() + ":" + to);
        return count == null ? 0 : Math.min(50, count.get() * 5);
    }

    public void clearGame(String gameId) {
        if (gameId != null) {
            gameTrajectories.remove(gameId);
        }
    }

    private String stateActionKey(String stateKey, String from, String to) {
        return stateKey + "|" + from + "->" + to;
    }

    private record PlayedMove(String stateKey, Player player, String from, String to) {
    }

    private static final class MoveStats {
        private double totalReward;
        private int visits;

        synchronized void update(double delta) {
            this.totalReward += delta;
            this.visits++;
        }

        synchronized double averageReward() {
            return visits == 0 ? 0.0 : totalReward / visits;
        }
    }
}
