import { useEffect, useState } from 'react';
import { createNewGame, fetchBoardConfig, fetchValidMoves, makeMove } from './api/gameApi';
import { GameBoard } from './components/game/GameBoard';
import { GameStatus } from './components/game/GameStatus';
import { NewGameButton } from './components/game/NewGameButton';
import type { BoardConfig, GameState } from './types/game';
import {
  playLionCaptureSound,
  playNormalMoveSound,
  playVictorySound,
} from './utils/soundEffects';

export interface ScoreBoard {
  goats: number;
  lions: number;
}

export function App() {
  const [boardConfig, setBoardConfig] = useState<BoardConfig | null>(null);
  const [gameState, setGameState] = useState<GameState | null>(null);
  const [selectedPosition, setSelectedPosition] = useState<string | null>(null);
  const [validDestinations, setValidDestinations] = useState<string[]>([]);
  const [notification, setNotification] = useState<{ id: number; message: string } | null>(null);
  const [scores, setScores] = useState<ScoreBoard>({ goats: 0, lions: 0 });
  const [muted, setMuted] = useState<boolean>(() => {
    try {
      return localStorage.getItem('shir-o-boz-muted') === 'true';
    } catch {
      return false;
    }
  });
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const showToast = (message: string) => {
    setNotification({ id: Date.now(), message });
  };

  useEffect(() => {
    if (!notification) return;
    const timer = window.setTimeout(() => setNotification(null), 2600);
    return () => window.clearTimeout(timer);
  }, [notification]);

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

  const startNewGame = async () => {
    try {
      setError(null);
      setSelectedPosition(null);
      setValidDestinations([]);
      setNotification(null);
      const newGame = await createNewGame();
      setGameState(newGame);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to start game');
    }
  };

  useEffect(() => {
    let active = true;
    async function init() {
      try {
        const [config, newGame] = await Promise.all([fetchBoardConfig(), createNewGame()]);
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

  const handlePositionClick = async (positionId: string) => {
    if (!gameState || gameState.status !== 'PLAYING') return;

    if (selectedPosition && validDestinations.includes(positionId)) {
      try {
        const result = await makeMove(gameState.gameId, selectedPosition, positionId);
        if (result.valid) {
          const wasLionTurn = gameState.currentTurn === 'LIONS';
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
            <p className="subtitle">Traditional Afghan Lion &amp; Goats</p>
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
          <NewGameButton status={gameState.status} onConfirmNewGame={startNewGame} />
        </div>
      </header>

      <GameStatus gameState={gameState} scores={scores} />

      <main className="board-container">
        <GameBoard
          boardConfig={boardConfig}
          gameState={gameState}
          scores={scores}
          selectedPosition={selectedPosition}
          validDestinations={validDestinations}
          onPositionClick={handlePositionClick}
          onNewGame={startNewGame}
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
