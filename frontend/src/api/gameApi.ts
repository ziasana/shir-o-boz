import type { BoardConfig, GameSetupOptions, GameState, MoveResult } from '../types/game';

const API_ORIGIN = import.meta.env.VITE_API_BASE_URL?.replace(/\/+$/, '');
const API_BASE = API_ORIGIN ? `${API_ORIGIN}/api` : '/api';

async function handleResponse<T>(res: Response): Promise<T> {
  if (!res.ok) {
    const text = await res.text();
    throw new Error(text || `Request failed with status ${res.status}`);
  }
  return res.json() as Promise<T>;
}

export async function fetchBoardConfig(): Promise<BoardConfig> {
  const res = await fetch(`${API_BASE}/board-config`);
  return handleResponse<BoardConfig>(res);
}

export async function createNewGame(options?: GameSetupOptions): Promise<GameState> {
  const res = await fetch(`${API_BASE}/games`, {
    method: 'POST',
    headers: options ? { 'Content-Type': 'application/json' } : undefined,
    body: options ? JSON.stringify(options) : undefined,
  });
  return handleResponse<GameState>(res);
}

export async function requestAiMove(gameId: string): Promise<MoveResult> {
  const res = await fetch(`${API_BASE}/games/${encodeURIComponent(gameId)}/ai-move`, {
    method: 'POST',
  });
  return res.json() as Promise<MoveResult>;
}

export async function fetchValidMoves(gameId: string, from: string): Promise<string[]> {
  const res = await fetch(
    `${API_BASE}/games/${encodeURIComponent(gameId)}/valid-moves?from=${encodeURIComponent(from)}`
  );
  return handleResponse<string[]>(res);
}

export async function makeMove(gameId: string, from: string, to: string): Promise<MoveResult> {
  const res = await fetch(`${API_BASE}/games/${encodeURIComponent(gameId)}/move`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ from, to }),
  });
  return res.json() as Promise<MoveResult>;
}
