package com.shiroboz.game.model;

public class CaptureLine {
    private String from;
    private String over;
    private String to;

    public CaptureLine() {
    }

    public CaptureLine(String from, String over, String to) {
        this.from = from;
        this.over = over;
        this.to = to;
    }

    public String getFrom() {
        return from;
    }

    public void setFrom(String from) {
        this.from = from;
    }

    public String getOver() {
        return over;
    }

    public void setOver(String over) {
        this.over = over;
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }
}
