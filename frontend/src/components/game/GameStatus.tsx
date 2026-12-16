import type { GameState } from '../../types/game';

interface GameStatusProps {
  gameState: GameState;
  notification: string | null;
}

export function GameStatus({ gameState, notification }: GameStatusProps) {
  const remainingGoats = gameState.pieces.filter((p) => p.type === 'GOAT').length;
  const isFinished = gameState.status === 'GOATS_WON' || gameState.status === 'LIONS_WON';

  return (
    <div className="status-panel">
      <div className="status-row">
        <div className={`turn-pill ${gameState.currentTurn === 'GOATS' ? 'turn-goats' : 'turn-lions'}`}>
          {isFinished ? (
            gameState.winner === 'GOATS' ? '🐐 Goats Win!' : '🦁 Lions Win!'
          ) : gameState.currentTurn === 'GOATS' ? (
            "🐐 Goats' Turn"
          ) : (
            "🦁 Lions' Turn"
          )}
        </div>

        <div className="counters">
          <span className="counter-chip">Goats Left: <strong>{remainingGoats}</strong></span>
          <span className="counter-chip">Captured: <strong>{gameState.capturedGoats}</strong></span>
        </div>
      </div>

      {notification && <div className="notification-banner">{notification}</div>}
    </div>
  );
}
