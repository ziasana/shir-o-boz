package com.shiroboz.game.model;

public class Piece {
    private String id;
    private PieceType type;
    private String positionId;

    public Piece() {
    }

    public Piece(String id, PieceType type, String positionId) {
        this.id = id;
        this.type = type;
        this.positionId = positionId;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public PieceType getType() {
        return type;
    }

    public void setType(PieceType type) {
        this.type = type;
    }

    public String getPositionId() {
        return positionId;
    }

    public void setPositionId(String positionId) {
        this.positionId = positionId;
    }
}
