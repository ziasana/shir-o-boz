package com.shiroboz.game.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GameState {
    private String gameId;
    private List<Piece> pieces = new ArrayList<>();
    private Player currentTurn;
    private GameStatus status = GameStatus.NEW;
    private int capturedGoats;
    private Player winner;

    public String getGameId() {
        return gameId;
    }

    public void setGameId(String gameId) {
        this.gameId = gameId;
    }

    public List<Piece> getPieces() {
        return pieces;
    }

    public void setPieces(List<Piece> pieces) {
        this.pieces = pieces;
    }

    public Player getCurrentTurn() {
        return currentTurn;
    }

    public void setCurrentTurn(Player currentTurn) {
        this.currentTurn = currentTurn;
    }

    public GameStatus getStatus() {
        return status;
    }

    public void setStatus(GameStatus status) {
        this.status = status;
    }

    public int getCapturedGoats() {
        return capturedGoats;
    }

    public void setCapturedGoats(int capturedGoats) {
        this.capturedGoats = capturedGoats;
    }

    public Player getWinner() {
        return winner;
    }

    public void setWinner(Player winner) {
        this.winner = winner;
    }

    public List<Piece> getPiecesAt(String positionId) {
        return pieces.stream()
                .filter(p -> p.getPositionId().equals(positionId))
                .toList();
    }

    public boolean isEmpty(String positionId) {
        return pieces.stream().noneMatch(p -> p.getPositionId().equals(positionId));
    }

    public Optional<Piece> findFirstPieceAt(String positionId, PieceType type) {
        return pieces.stream()
                .filter(p -> p.getPositionId().equals(positionId) && p.getType() == type)
                .findFirst();
    }

    public List<Piece> getLions() {
        return pieces.stream()
                .filter(p -> p.getType() == PieceType.LION)
                .toList();
    }

    public long getRemainingGoats() {
        return pieces.stream()
                .filter(p -> p.getType() == PieceType.GOAT)
                .count();
    }
}
