import { useEffect, useState } from 'react';
import { createNewGame, fetchBoardConfig, fetchValidMoves, makeMove } from './api/gameApi';
import { GameBoard } from './components/game/GameBoard';
import { GameStatus } from './components/game/GameStatus';
import { NewGameButton } from './components/game/NewGameButton';
import type { BoardConfig, GameState } from './types/game';

export function App() {
  const [boardConfig, setBoardConfig] = useState<BoardConfig | null>(null);
  const [gameState, setGameState] = useState<GameState | null>(null);
  const [selectedPosition, setSelectedPosition] = useState<string | null>(null);
  const [validDestinations, setValidDestinations] = useState<string[]>([]);
  const [notification, setNotification] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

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

    // If clicking a valid destination for the currently selected piece, execute the move
    if (selectedPosition && validDestinations.includes(positionId)) {
      try {
        const result = await makeMove(gameState.gameId, selectedPosition, positionId);
        if (result.valid) {
          setGameState(result.gameState);
          setSelectedPosition(null);
          setValidDestinations([]);
          setNotification(result.captured ? '🦁 Lion captured a goat!' : null);
        } else {
          setNotification(result.message);
        }
      } catch (err) {
        setNotification(err instanceof Error ? err.message : 'Move failed');
      }
      return;
    }

    // Deselect if tapping the already-selected position
    if (selectedPosition === positionId) {
      setSelectedPosition(null);
      setValidDestinations([]);
      return;
    }

    // Check if there is a piece belonging to the current player at this position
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
      setNotification(null);
    } catch (err) {
      setNotification(err instanceof Error ? err.message : 'Failed to fetch valid moves');
    }
  };

  if (loading) {
    return <div className="app-shell"><p className="loading-text">Loading Shir-o-Boz...</p></div>;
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
        <div>
          <h1>Shir-o-Boz</h1>
          <p className="subtitle">Lion &amp; Goats</p>
        </div>
        <NewGameButton status={gameState.status} onConfirmNewGame={startNewGame} />
      </header>

      <GameStatus gameState={gameState} notification={notification} />

      <main className="board-container">
        <GameBoard
          boardConfig={boardConfig}
          gameState={gameState}
          selectedPosition={selectedPosition}
          validDestinations={validDestinations}
          onPositionClick={handlePositionClick}
        />
      </main>
    </div>
  );
}

export default App;
