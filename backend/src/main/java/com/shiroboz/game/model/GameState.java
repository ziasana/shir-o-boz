package com.shiroboz.game.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GameState {
    private String gameId;
    private List<Piece> pieces = new ArrayList<>();
    private Player currentTurn;
    private GameStatus status = GameStatus.NEW;
    private GameMode mode = GameMode.TWO_PLAYER;
    private Player humanPlayer;
    private AiDifficulty difficulty = AiDifficulty.MEDIUM;
    private int capturedGoats;
    private Player winner;
    private List<String> recentStateKeys = new ArrayList<>();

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

    public GameMode getMode() {
        return mode;
    }

    public void setMode(GameMode mode) {
        this.mode = mode;
    }

    public Player getHumanPlayer() {
        return humanPlayer;
    }

    public void setHumanPlayer(Player humanPlayer) {
        this.humanPlayer = humanPlayer;
    }

    public AiDifficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(AiDifficulty difficulty) {
        this.difficulty = difficulty;
    }

    public List<String> getRecentStateKeys() {
        return recentStateKeys;
    }

    public void setRecentStateKeys(List<String> recentStateKeys) {
        this.recentStateKeys = recentStateKeys;
    }

    public GameState deepCopy() {
        GameState copy = new GameState();
        copy.setGameId(this.gameId);
        copy.setCurrentTurn(this.currentTurn);
        copy.setStatus(this.status);
        copy.setMode(this.mode);
        copy.setHumanPlayer(this.humanPlayer);
        copy.setDifficulty(this.difficulty);
        copy.setCapturedGoats(this.capturedGoats);
        copy.setWinner(this.winner);
        List<Piece> copiedPieces = new ArrayList<>(this.pieces.size());
        for (Piece p : this.pieces) {
            copiedPieces.add(new Piece(p.getId(), p.getType(), p.getPositionId()));
        }
        copy.setPieces(copiedPieces);
        return copy;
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
