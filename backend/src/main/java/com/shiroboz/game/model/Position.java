package com.shiroboz.game.model;

public class Position {
    private String id;
    private int row;
    private int col;
    private int x;
    private int y;
    private PositionType type;

    public Position() {
    }

    public Position(String id, int row, int col, int x, int y, PositionType type) {
        this.id = id;
        this.row = row;
        this.col = col;
        this.x = x;
        this.y = y;
        this.type = type;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public int getCol() {
        return col;
    }

    public void setCol(int col) {
        this.col = col;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public PositionType getType() {
        return type;
    }

    public void setType(PositionType type) {
        this.type = type;
    }
}
