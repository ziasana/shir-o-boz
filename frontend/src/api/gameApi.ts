import type { BoardConfig, GameSetupOptions, GameState, MoveResult } from '../types/game';

const API_ORIGIN = import.meta.env.VITE_API_BASE_URL?.replace(/\/+$/, '');
const API_BASE = API_ORIGIN ? `${API_ORIGIN}/api` : '/api';
const API_REQUEST_TIMEOUT_MS = 15_000;
let boardConfigRequest: Promise<BoardConfig> | null = null;

async function fetchWithTimeout(input: RequestInfo | URL, init?: RequestInit): Promise<Response> {
  const controller = new AbortController();
  const timeoutId = window.setTimeout(() => controller.abort(), API_REQUEST_TIMEOUT_MS);

  try {
    return await fetch(input, { ...init, signal: controller.signal });
  } catch (error) {
    if (error instanceof Error && error.name === 'AbortError') {
      throw new Error('The server took too long to respond. Please try again.');
    }
    throw error;
  } finally {
    window.clearTimeout(timeoutId);
  }
}

async function handleResponse<T>(res: Response): Promise<T> {
  if (!res.ok) {
    const text = await res.text();
    throw new Error(text || `Request failed with status ${res.status}`);
  }
  return res.json() as Promise<T>;
}

export async function fetchBoardConfig(): Promise<BoardConfig> {
  if (!boardConfigRequest) {
    boardConfigRequest = fetchWithTimeout(`${API_BASE}/board-config`)
      .then(handleResponse<BoardConfig>)
      .catch((error: unknown) => {
        boardConfigRequest = null;
        throw error;
      });
  }
  return boardConfigRequest;
}

export async function createNewGame(options?: GameSetupOptions): Promise<GameState> {
  const res = await fetchWithTimeout(`${API_BASE}/games`, {
    method: 'POST',
    headers: options ? { 'Content-Type': 'application/json' } : undefined,
    body: options ? JSON.stringify(options) : undefined,
  });
  return handleResponse<GameState>(res);
}

export async function requestAiMove(gameId: string): Promise<MoveResult> {
  const res = await fetchWithTimeout(`${API_BASE}/games/${encodeURIComponent(gameId)}/ai-move`, {
    method: 'POST',
  });
  return handleResponse<MoveResult>(res);
}

export async function makeMove(gameId: string, from: string, to: string): Promise<MoveResult> {
  const res = await fetchWithTimeout(`${API_BASE}/games/${encodeURIComponent(gameId)}/move`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ from, to }),
  });
  return handleResponse<MoveResult>(res);
}
