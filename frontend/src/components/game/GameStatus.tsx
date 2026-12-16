import type { ScoreBoard } from '../../App';
import type { GameState } from '../../types/game';

interface GameStatusProps {
  gameState: GameState;
  scores: ScoreBoard;
}

export function GameStatus({ gameState, scores }: GameStatusProps) {
  const remainingGoats = gameState.pieces.filter((p) => p.type === 'GOAT').length;
  const isPlaying = gameState.status === 'PLAYING';
  const goatsActive = isPlaying && gameState.currentTurn === 'GOATS';
  const lionsActive = isPlaying && gameState.currentTurn === 'LIONS';

  return (
    <div className="status-panel">
      <div className="scoreboard-grid">
        <div className={`player-card player-goats ${goatsActive ? 'player-active-goats' : ''}`}>
          <div className="player-card-header">
            <span className="player-name">🐐 Goats</span>
            <span className="player-wins">Wins: {scores.goats}</span>
          </div>
          <div className="player-card-meta">
            <span>On Board: <strong>{remainingGoats}</strong></span>
            {goatsActive && <span className="turn-dot turn-dot-goats">Your Turn</span>}
          </div>
        </div>

        <div className={`player-card player-lions ${lionsActive ? 'player-active-lions' : ''}`}>
          <div className="player-card-header">
            <span className="player-name">🦁 Lions</span>
            <span className="player-wins">Wins: {scores.lions}</span>
          </div>
          <div className="player-card-meta">
            <span>Captured: <strong>{gameState.capturedGoats}</strong></span>
            {lionsActive && <span className="turn-dot turn-dot-lions">Your Turn</span>}
          </div>
        </div>
      </div>
    </div>
  );
}
