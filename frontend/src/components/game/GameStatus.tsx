import type { ScoreBoard } from '../../App';
import type { GameState } from '../../types/game';

interface GameStatusProps {
  gameState: GameState;
  scores: ScoreBoard;
  aiThinking: boolean;
  isSubmittingMove: boolean;
}

export function GameStatus({ gameState, scores, aiThinking, isSubmittingMove }: GameStatusProps) {
  const remainingGoats = gameState.pieces.filter((p) => p.type === 'GOAT').length;
  const isPlaying = gameState.status === 'PLAYING';
  const goatsActive = isPlaying && gameState.currentTurn === 'GOATS';
  const lionsActive = isPlaying && gameState.currentTurn === 'LIONS';

  const isVsAi = gameState.mode === 'VS_AI';
  const goatsRole = isVsAi ? (gameState.humanPlayer === 'GOATS' ? 'You' : 'CPU') : null;
  const lionsRole = isVsAi ? (gameState.humanPlayer === 'LIONS' ? 'You' : 'CPU') : null;

  return (
    <div className="status-panel">
      <div className="scoreboard-grid">
        <div className={`player-card player-goats ${goatsActive ? 'player-active-goats' : ''}`}>
          <div className="player-card-header">
            <span className="player-name">
              🐐 Goats {goatsRole && <span className="role-tag">({goatsRole})</span>}
            </span>
            <span className="player-wins">Wins: {scores.goats}</span>
          </div>
          <div className="player-card-meta">
            <span>On Board: <strong>{remainingGoats}</strong></span>
            {goatsActive && (
              <span className="turn-dot turn-dot-goats">
                {isSubmittingMove
                  ? 'Moving...'
                  : aiThinking && goatsRole === 'CPU'
                    ? 'Thinking...'
                    : 'Turn'}
              </span>
            )}
          </div>
        </div>

        <div className={`player-card player-lions ${lionsActive ? 'player-active-lions' : ''}`}>
          <div className="player-card-header">
            <span className="player-name">
              🦁 Lions {lionsRole && <span className="role-tag">({lionsRole})</span>}
            </span>
            <span className="player-wins">Wins: {scores.lions}</span>
          </div>
          <div className="player-card-meta">
            <span>Captured: <strong>{gameState.capturedGoats}</strong></span>
            {lionsActive && (
              <span className="turn-dot turn-dot-lions">
                {isSubmittingMove
                  ? 'Moving...'
                  : aiThinking && lionsRole === 'CPU'
                    ? 'Thinking...'
                    : 'Turn'}
              </span>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
