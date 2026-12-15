package com.shiroboz.game.board;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class BoardLoader {
    private static final String CONFIG_PATH = "/board-config.json";

    private final BoardConfig boardConfig;
    private final Board board;

    public BoardLoader() {
        this.boardConfig = loadConfig(CONFIG_PATH);
        this.board = new Board(this.boardConfig);
    }

    public static BoardConfig loadConfig(String resourcePath) {
        ObjectMapper mapper = new ObjectMapper();
        try (InputStream is = BoardLoader.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IllegalStateException("Board configuration not found on classpath: " + resourcePath);
            }
            return mapper.readValue(is, BoardConfig.class);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load board configuration from: " + resourcePath, e);
        }
    }

    public BoardConfig getBoardConfig() {
        return boardConfig;
    }

    public Board getBoard() {
        return board;
    }
}
