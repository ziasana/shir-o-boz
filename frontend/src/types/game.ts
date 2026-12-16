export type Player = 'GOATS' | 'LIONS';
export type GameStatus = 'NEW' | 'PLAYING' | 'GOATS_WON' | 'LIONS_WON' | 'DRAW';
export type GameMode = 'TWO_PLAYER' | 'VS_AI';
export type AiDifficulty = 'EASY' | 'MEDIUM' | 'HARD';
export type PieceType = 'GOAT' | 'LION';
export type PositionType = 'NORMAL' | 'TREASURE';

export interface GameSetupOptions {
  mode: GameMode;
  humanPlayer: Player;
  difficulty: AiDifficulty;
}

export interface Position {
  id: string;
  row: number;
  col: number;
  x: number;
  y: number;
  type: PositionType;
}

export interface CaptureLine {
  from: string;
  over: string;
  to: string;
}

export interface BoardConfig {
  board: {
    rows: number;
    cols: number;
    treasurePosition: string;
    positions: Position[];
    connections: [string, string][];
    captureLines: CaptureLine[];
  };
}

export interface Piece {
  id: string;
  type: PieceType;
  positionId: string;
}

export interface GameState {
  gameId: string;
  pieces: Piece[];
  currentTurn: Player;
  status: GameStatus;
  mode: GameMode;
  humanPlayer: Player | null;
  difficulty: AiDifficulty;
  capturedGoats: number;
  winner: Player | null;
}

export interface MoveResult {
  valid: boolean;
  captured: boolean;
  capturedAt: string | null;
  message: string;
  gameState: GameState;
}
