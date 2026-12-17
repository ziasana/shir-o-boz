import { useCallback, useEffect, useRef, useState } from 'react';
import {
  createNewGame,
  fetchBoardConfig,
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

function getValidDestinations(
  boardConfig: BoardConfig,
  gameState: GameState,
  from: string
): string[] {
  const { connections, captureLines, positions, treasurePosition } = boardConfig.board;
  const occupied = new Set(gameState.pieces.map((piece) => piece.positionId));
  const neighbors = connections.flatMap(([a, b]) =>
    a === from ? [b] : b === from ? [a] : []
  );

  if (gameState.currentTurn === 'GOATS') {
    return [...new Set(neighbors.filter((position) => !occupied.has(position)))];
  }

  const treasurePositions = new Set([
    treasurePosition,
    ...positions.filter((position) => position.type === 'TREASURE').map((position) => position.id),
  ]);
  const destinations = neighbors.filter(
    (position) => !occupied.has(position) && !treasurePositions.has(position)
  );
  const goatPositions = new Set(
    gameState.pieces
      .filter((piece) => piece.type === 'GOAT')
      .map((piece) => piece.positionId)
  );

  for (const line of captureLines) {
    if (line.from === from && goatPositions.has(line.over) && !occupied.has(line.to)) {
      destinations.push(line.to);
    }
  }

  return [...new Set(destinations)];
}

export function App() {
  const [boardConfig, setBoardConfig] = useState<BoardConfig | null>(null);
  const [gameState, setGameState] = useState<GameState | null>(null);
  const [gameOptions, setGameOptions] = useState<GameSetupOptions>(DEFAULT_OPTIONS);
  const [selectedPosition, setSelectedPosition] = useState<string | null>(null);
  const [validDestinations, setValidDestinations] = useState<string[]>([]);
  const [notification, setNotification] = useState<{ id: number; message: string } | null>(null);
  const [scores, setScores] = useState<ScoreBoard>({ goats: 0, lions: 0 });
  const [aiThinking, setAiThinking] = useState(false);
  const [isSubmittingMove, setIsSubmittingMove] = useState(false);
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
    if (
      !boardConfig ||
      !gameState ||
      gameState.status !== 'PLAYING' ||
      isAiTurn ||
      aiThinking ||
      isSubmittingMove
    ) {
      return;
    }

    if (selectedPosition && validDestinations.includes(positionId)) {
      setIsSubmittingMove(true);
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
      } finally {
        setIsSubmittingMove(false);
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

    setSelectedPosition(positionId);
    setValidDestinations(getValidDestinations(boardConfig, gameState, positionId));
  };

  if (loading) {
    return (
      <div className="app-shell" aria-busy="true">
        <header className="app-header">
          <div className="brand">
            <img
              className="brand-logo"
              src="/branding/logo-header.png"
              alt=""
              width={560}
              height={560}
            />
            <div>
              <h1>Shir-o-Boz</h1>
              <p className="subtitle">Loading your game...</p>
            </div>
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

        <div className="game-status-row">
          <section className="status-panel" aria-label="Loading game status" aria-hidden="true">
            <div className="scoreboard-grid">
              {[0, 1].map((card) => (
                <div className="player-card loading-status-card" key={card}>
                  <span className="loading-line loading-line-title" />
                  <span className="loading-line loading-line-detail" />
                </div>
              ))}
            </div>
          </section>
          <div className="game-actions" role="group" aria-label="Game controls">
            <button
              type="button"
              className={`sound-toggle-btn ${muted ? 'sound-muted' : ''}`}
              onClick={toggleMute}
              aria-label={muted ? 'Unmute sound' : 'Mute sound'}
              aria-pressed={muted}
              title={muted ? 'Unmute sound' : 'Mute sound'}
            >
              {muted ? '🔇' : '🔊'}
            </button>
            <button type="button" className="new-game-btn" disabled>
              New Game
            </button>
          </div>
        </div>

        <main className="board-container" aria-label="Loading game board">
          <div className="board-frame">
            <div className="board-canvas board-loading" role="status" aria-label="Loading board">
              <div className="board-loading-grid" aria-hidden="true">
                {Array.from({ length: 25 }, (_, index) => (
                  <span
                    className={`board-loading-node ${index === 12 ? 'board-loading-center' : ''}`}
                    key={index}
                  />
                ))}
              </div>
              <span className="board-loading-label">Preparing the board...</span>
            </div>
          </div>
        </main>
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
          <img
            className="brand-logo"
            src="/branding/logo-header.png"
            alt=""
            width={560}
            height={560}
          />
          <div>
            <h1>Shir-o-Boz</h1>
            <p className="subtitle">
              {gameState.mode === 'VS_AI'
                ? `vs Computer (${gameState.difficulty.toLowerCase()})`
                : '2 Players (Pass & Play)'}
            </p>
          </div>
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

      <div className="game-status-row">
        <GameStatus
          gameState={gameState}
          scores={scores}
          aiThinking={aiThinking}
          isSubmittingMove={isSubmittingMove}
        />
        <div className="game-actions" role="group" aria-label="Game controls">
          <button
            type="button"
            className={`sound-toggle-btn ${muted ? 'sound-muted' : ''}`}
            onClick={toggleMute}
            aria-label={muted ? 'Unmute sound' : 'Mute sound'}
            aria-pressed={muted}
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
      </div>

      <main className="board-container" ref={boardContainerRef}>
        <GameBoard
          boardConfig={boardConfig}
          gameState={gameState}
          scores={scores}
          selectedPosition={selectedPosition}
          validDestinations={validDestinations}
          isFullscreen={isBoardFullscreen}
          isInteractionDisabled={isAiTurn || aiThinking || isSubmittingMove}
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
