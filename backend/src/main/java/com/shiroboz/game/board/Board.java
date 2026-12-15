package com.shiroboz.game.board;

import com.shiroboz.game.model.CaptureLine;
import com.shiroboz.game.model.Position;
import com.shiroboz.game.model.PositionType;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class Board {
    private final Map<String, Position> positionsById;
    private final Map<String, Set<String>> connections;
    private final Map<String, List<CaptureLine>> captureLinesByFrom;
    private final String treasurePositionId;

    public Board(BoardConfig config) {
        BoardConfig.BoardSection boardSection = config.getBoard();
        this.treasurePositionId = boardSection.getTreasurePosition();

        Map<String, Position> posMap = new HashMap<>();
        Map<String, Set<String>> adjMap = new HashMap<>();
        for (Position pos : boardSection.getPositions()) {
            posMap.put(pos.getId(), pos);
            adjMap.put(pos.getId(), new HashSet<>());
        }

        for (List<String> edge : boardSection.getConnections()) {
            if (edge.size() != 2) {
                throw new IllegalArgumentException("Invalid edge definition: " + edge);
            }
            String a = edge.get(0);
            String b = edge.get(1);
            if (!posMap.containsKey(a) || !posMap.containsKey(b)) {
                throw new IllegalArgumentException("Edge references unknown position: " + edge);
            }
            adjMap.get(a).add(b);
            adjMap.get(b).add(a);
        }

        Map<String, List<CaptureLine>> linesMap = new HashMap<>();
        if (boardSection.getCaptureLines() != null) {
            boardSection.getCaptureLines().forEach(line ->
                    linesMap.computeIfAbsent(line.getFrom(), k -> new java.util.ArrayList<>()).add(line)
            );
        }

        this.positionsById = Collections.unmodifiableMap(posMap);
        this.connections = Collections.unmodifiableMap(adjMap);
        this.captureLinesByFrom = Collections.unmodifiableMap(linesMap);
    }

    public boolean hasPosition(String positionId) {
        return positionId != null && positionsById.containsKey(positionId);
    }

    public Optional<Position> getPosition(String positionId) {
        return Optional.ofNullable(positionsById.get(positionId));
    }

    public boolean isTreasure(String positionId) {
        Position pos = positionsById.get(positionId);
        return (pos != null && pos.getType() == PositionType.TREASURE)
                || (treasurePositionId != null && treasurePositionId.equals(positionId));
    }

    public boolean isConnected(String from, String to) {
        Set<String> neighbors = connections.get(from);
        return neighbors != null && neighbors.contains(to);
    }

    public Set<String> getNeighbors(String positionId) {
        return connections.getOrDefault(positionId, Collections.emptySet());
    }

    public List<CaptureLine> getCaptureLinesFrom(String from) {
        return captureLinesByFrom.getOrDefault(from, Collections.emptyList());
    }

    public Optional<CaptureLine> findCaptureLine(String from, String to) {
        return getCaptureLinesFrom(from).stream()
                .filter(line -> line.getTo().equals(to))
                .findFirst();
    }

    public String getTreasurePositionId() {
        return treasurePositionId;
    }
}
