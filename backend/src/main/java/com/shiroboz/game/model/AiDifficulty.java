package com.shiroboz.game.model;

public enum AiDifficulty {
    EASY(1),
    MEDIUM(3),
    HARD(6);

    private final int searchDepth;

    AiDifficulty(int searchDepth) {
        this.searchDepth = searchDepth;
    }

    public int getSearchDepth() {
        return searchDepth;
    }
}
