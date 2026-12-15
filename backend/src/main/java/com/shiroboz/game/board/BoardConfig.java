package com.shiroboz.game.board;

import com.shiroboz.game.model.CaptureLine;
import com.shiroboz.game.model.Position;

import java.util.List;

public class BoardConfig {
    private BoardSection board;
    private InitialSetupSection initialSetup;

    public BoardSection getBoard() {
        return board;
    }

    public void setBoard(BoardSection board) {
        this.board = board;
    }

    public InitialSetupSection getInitialSetup() {
        return initialSetup;
    }

    public void setInitialSetup(InitialSetupSection initialSetup) {
        this.initialSetup = initialSetup;
    }

    public static class BoardSection {
        private int rows;
        private int cols;
        private String treasurePosition;
        private List<Position> positions;
        private List<List<String>> connections;
        private List<CaptureLine> captureLines;

        public int getRows() {
            return rows;
        }

        public void setRows(int rows) {
            this.rows = rows;
        }

        public int getCols() {
            return cols;
        }

        public void setCols(int cols) {
            this.cols = cols;
        }

        public String getTreasurePosition() {
            return treasurePosition;
        }

        public void setTreasurePosition(String treasurePosition) {
            this.treasurePosition = treasurePosition;
        }

        public List<Position> getPositions() {
            return positions;
        }

        public void setPositions(List<Position> positions) {
            this.positions = positions;
        }

        public List<List<String>> getConnections() {
            return connections;
        }

        public void setConnections(List<List<String>> connections) {
            this.connections = connections;
        }

        public List<CaptureLine> getCaptureLines() {
            return captureLines;
        }

        public void setCaptureLines(List<CaptureLine> captureLines) {
            this.captureLines = captureLines;
        }
    }

    public static class InitialSetupSection {
        private GoatsSetup goats;
        private LionsSetup lions;

        public GoatsSetup getGoats() {
            return goats;
        }

        public void setGoats(GoatsSetup goats) {
            this.goats = goats;
        }

        public LionsSetup getLions() {
            return lions;
        }

        public void setLions(LionsSetup lions) {
            this.lions = lions;
        }
    }

    public static class GoatsSetup {
        private int total;
        private boolean stackableAtStart;
        private List<GoatGroup> groups;

        public int getTotal() {
            return total;
        }

        public void setTotal(int total) {
            this.total = total;
        }

        public boolean isStackableAtStart() {
            return stackableAtStart;
        }

        public void setStackableAtStart(boolean stackableAtStart) {
            this.stackableAtStart = stackableAtStart;
        }

        public List<GoatGroup> getGroups() {
            return groups;
        }

        public void setGroups(List<GoatGroup> groups) {
            this.groups = groups;
        }
    }

    public static class GoatGroup {
        private int area;
        private int count;
        private List<String> positions;

        public int getArea() {
            return area;
        }

        public void setArea(int area) {
            this.area = area;
        }

        public int getCount() {
            return count;
        }

        public void setCount(int count) {
            this.count = count;
        }

        public List<String> getPositions() {
            return positions;
        }

        public void setPositions(List<String> positions) {
            this.positions = positions;
        }
    }

    public static class LionsSetup {
        private int total;
        private List<String> positions;

        public int getTotal() {
            return total;
        }

        public void setTotal(int total) {
            this.total = total;
        }

        public List<String> getPositions() {
            return positions;
        }

        public void setPositions(List<String> positions) {
            this.positions = positions;
        }
    }
}
