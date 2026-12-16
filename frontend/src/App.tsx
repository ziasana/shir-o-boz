import { useCallback, useEffect, useRef, useState } from 'react';
import {
  createNewGame,
  fetchBoardConfig,
  fetchValidMoves,
  makeMove,
  requestAiMove,
} from './api/gameApi';
import { GameBoard } from './components/game/GameBoard';
import { GameStatus } from './components/game/GameStatus';
import { NewGameButton } from './components/game/NewGameButton';
import type { BoardConfig, GameSetupOptions, GameState, MoveResult } from './types/game';
import {
  playLionCaptureSound,
  playNormalMoveSound,
  playVictorySound,
} from './utils/soundEffects';

export interface ScoreBoard {
  goats: number;
  lions: number;
}

const DEFAULT_OPTIONS: GameSetupOptions = {
  mode: 'VS_AI',
  humanPlayer: 'GOATS',
  difficulty: 'MEDIUM',
};

export function App() {
  const [boardConfig, setBoardConfig] = useState<BoardConfig | null>(null);
  const [gameState, setGameState] = useState<GameState | null>(null);
  const [gameOptions, setGameOptions] = useState<GameSetupOptions>(DEFAULT_OPTIONS);
  const [selectedPosition, setSelectedPosition] = useState<string | null>(null);
  const [validDestinations, setValidDestinations] = useState<string[]>([]);
  const [notification, setNotification] = useState<{ id: number; message: string } | null>(null);
  const [scores, setScores] = useState<ScoreBoard>({ goats: 0, lions: 0 });
  const [aiThinking, setAiThinking] = useState(false);
  const [isBoardFullscreen, setIsBoardFullscreen] = useState(false);
  const boardContainerRef = useRef<HTMLElement>(null);
  const [muted, setMuted] = useState<boolean>(() => {
    try {
      return localStorage.getItem('shir-o-boz-muted') === 'true';
    } catch {
      return false;
    }
  });
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const showToast = useCallback((message: string) => {
    setNotification({ id: Date.now(), message });
  }, []);

  useEffect(() => {
    if (!notification) return;
    const timer = window.setTimeout(() => setNotification(null), 2600);
    return () => window.clearTimeout(timer);
  }, [notification]);

  useEffect(() => {
    const syncFullscreenState = () => {
      setIsBoardFullscreen(document.fullscreenElement === boardContainerRef.current);
    };
    document.addEventListener('fullscreenchange', syncFullscreenState);
    return () => document.removeEventListener('fullscreenchange', syncFullscreenState);
  }, []);

  const toggleBoardFullscreen = async () => {
    const boardContainer = boardContainerRef.current;
    if (!boardContainer) return;

    try {
      if (document.fullscreenElement === boardContainer) {
        await document.exitFullscreen();
      } else {
        await boardContainer.requestFullscreen();
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to change fullscreen mode');
    }
  };

  const toggleMute = () => {
    setMuted((prev) => {
      const next = !prev;
      try {
        localStorage.setItem('shir-o-boz-muted', String(next));
      } catch {
        // Ignore storage errors
      }
      return next;
    });
  };

  const applyMoveOutcome = useCallback(
    (result: MoveResult, wasLionTurn: boolean) => {
      const updated = result.gameState;
      setGameState(updated);
      setSelectedPosition(null);
      setValidDestinations([]);

      if (!muted) {
        if (result.captured) {
          playLionCaptureSound();
        } else {
          playNormalMoveSound(wasLionTurn);
        }
      }

      if (updated.status === 'GOATS_WON') {
        setScores((prev) => ({ ...prev, goats: prev.goats + 1 }));
        showToast('🐐 Goats blocked both lions!');
        if (!muted) playVictorySound();
      } else if (updated.status === 'LIONS_WON') {
        setScores((prev) => ({ ...prev, lions: prev.lions + 1 }));
        showToast('🦁 Lions reduced the goats below 5!');
        if (!muted) playVictorySound();
      } else if (result.captured) {
        showToast('🦁 Lion captured a goat!');
      }
    },
    [muted, showToast]
  );

  const startNewGame = async (options: GameSetupOptions = gameOptions) => {
    try {
      setError(null);
      setGameOptions(options);
      setSelectedPosition(null);
      setValidDestinations([]);
      setNotification(null);
      setAiThinking(false);
      const newGame = await createNewGame(options);
      setGameState(newGame);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to start game');
    }
  };

  useEffect(() => {
    let active = true;
    async function init() {
      try {
        const [config, newGame] = await Promise.all([
          fetchBoardConfig(),
          createNewGame(DEFAULT_OPTIONS),
        ]);
        if (!active) return;
        setBoardConfig(config);
        setGameState(newGame);
      } catch (err) {
        if (!active) return;
        setError(err instanceof Error ? err.message : 'Unable to connect to backend');
      } finally {
        if (active) setLoading(false);
      }
    }
    init();
    return () => {
      active = false;
    };
  }, []);

  // Automatically trigger AI move when it is the computer's turn
  const isAiTurn =
    gameState !== null &&
    gameState.status === 'PLAYING' &&
    gameState.mode === 'VS_AI' &&
    gameState.currentTurn !== gameState.humanPlayer;

  useEffect(() => {
    if (!isAiTurn || !gameState) return;
    let cancelled = false;
    setAiThinking(true);

    const timer = window.setTimeout(async () => {
      try {
        const wasLionTurn = gameState.currentTurn === 'LIONS';
        const result = await requestAiMove(gameState.gameId);
        if (cancelled) return;
        if (result.valid) {
          applyMoveOutcome(result, wasLionTurn);
        } else {
          showToast(result.message);
        }
      } catch (err) {
        if (!cancelled) {
          showToast(err instanceof Error ? err.message : 'Computer move failed');
        }
      } finally {
        if (!cancelled) setAiThinking(false);
      }
    }, 420);

    return () => {
      cancelled = true;
      window.clearTimeout(timer);
    };
  }, [isAiTurn, gameState, applyMoveOutcome, showToast]);

  const handlePositionClick = async (positionId: string) => {
    if (!gameState || gameState.status !== 'PLAYING' || isAiTurn || aiThinking) return;

    if (selectedPosition && validDestinations.includes(positionId)) {
      try {
        const wasLionTurn = gameState.currentTurn === 'LIONS';
        const result = await makeMove(gameState.gameId, selectedPosition, positionId);
        if (result.valid) {
          applyMoveOutcome(result, wasLionTurn);
        } else {
          showToast(result.message);
        }
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Move failed');
      }
      return;
    }

    if (selectedPosition === positionId) {
      setSelectedPosition(null);
      setValidDestinations([]);
      return;
    }

    const expectedType = gameState.currentTurn === 'GOATS' ? 'GOAT' : 'LION';
    const hasOwnPiece = gameState.pieces.some(
      (p) => p.positionId === positionId && p.type === expectedType
    );

    if (!hasOwnPiece) {
      setSelectedPosition(null);
      setValidDestinations([]);
      return;
    }

    try {
      const moves = await fetchValidMoves(gameState.gameId, positionId);
      setSelectedPosition(positionId);
      setValidDestinations(moves);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Failed to fetch valid moves');
    }
  };

  if (loading) {
    return (
      <div className="app-shell">
        <div className="loading-card">Loading Shir-o-Boz...</div>
      </div>
    );
  }

  if (error || !boardConfig || !gameState) {
    return (
      <div className="app-shell">
        <div className="error-card">
          <h2>Connection Error</h2>
          <p>{error ?? 'Could not load game'}</p>
          <button type="button" className="btn-primary" onClick={() => window.location.reload()}>
            Retry
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="app-shell">
      <header className="app-header">
        <div className="brand">
          <span className="brand-badge">🦁 vs 🐐</span>
          <div>
            <h1>Shir-o-Boz</h1>
            <p className="subtitle">
              {gameState.mode === 'VS_AI'
                ? `vs Computer (${gameState.difficulty.toLowerCase()})`
                : '2 Players (Pass & Play)'}
            </p>
          </div>
        </div>
        <div className="header-actions">
          <button
            type="button"
            className={`sound-toggle-btn ${muted ? 'sound-muted' : ''}`}
            onClick={toggleMute}
            aria-label={muted ? 'Unmute sound' : 'Mute sound'}
            title={muted ? 'Unmute sound' : 'Mute sound'}
          >
            {muted ? '🔇' : '🔊'}
          </button>
          <NewGameButton
            status={gameState.status}
            currentOptions={gameOptions}
            onStartGame={startNewGame}
          />
        </div>
      </header>

      <section className="game-intro" aria-labelledby="game-intro-title">
        <h2 id="game-intro-title">A classic battle of strategy</h2>
        <p>
          Lion and Goat is a traditional Afghan game, most commonly played in Hazara-inhabited
          regions. The goats work together to trap the lions, while the lions attempt to hunt the
          goats.
        </p>
      </section>

      <GameStatus gameState={gameState} scores={scores} aiThinking={aiThinking} />

      <main className="board-container" ref={boardContainerRef}>
        <GameBoard
          boardConfig={boardConfig}
          gameState={gameState}
          scores={scores}
          selectedPosition={selectedPosition}
          validDestinations={validDestinations}
          isFullscreen={isBoardFullscreen}
          onPositionClick={handlePositionClick}
          onToggleFullscreen={toggleBoardFullscreen}
          onNewGame={() => startNewGame(gameOptions)}
        />
      </main>

      {notification && (
        <div key={notification.id} className="toast-notification" role="status" aria-live="polite">
          {notification.message}
        </div>
      )}
    </div>
  );
}

export default App;
