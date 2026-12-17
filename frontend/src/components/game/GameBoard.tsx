import type { ScoreBoard } from '../../App';
import type { BoardConfig, GameState, Piece, Position } from '../../types/game';
import { GamePiece } from './GamePiece';

interface GameBoardProps {
  boardConfig: BoardConfig;
  gameState: GameState;
  scores: ScoreBoard;
  selectedPosition: string | null;
  validDestinations: string[];
  isFullscreen: boolean;
  isInteractionDisabled: boolean;
  onPositionClick: (positionId: string) => void;
  onToggleFullscreen: () => void;
  onNewGame: () => void;
}

const SVG_PADDING = 44;
const BOARD_SPAN = 400;
const VIEWBOX_SIZE = BOARD_SPAN + SVG_PADDING * 2;

export function GameBoard({
  boardConfig,
  gameState,
  scores,
  selectedPosition,
  validDestinations,
  isFullscreen,
  isInteractionDisabled,
  onPositionClick,
  onToggleFullscreen,
  onNewGame,
}: GameBoardProps) {
  const { positions, connections, treasurePosition } = boardConfig.board;

  const positionMap = new Map<string, Position>();
  for (const pos of positions) {
    positionMap.set(pos.id, pos);
  }

  const piecesByPosition = new Map<string, Piece[]>();
  for (const piece of gameState.pieces) {
    const existing = piecesByPosition.get(piece.positionId) ?? [];
    existing.push(piece);
    piecesByPosition.set(piece.positionId, existing);
  }

  const validSet = new Set(validDestinations);
  const isFinished = gameState.status === 'GOATS_WON' || gameState.status === 'LIONS_WON';
  const remainingGoats = gameState.pieces.filter((p) => p.type === 'GOAT').length;
  const goatsWon = gameState.winner === 'GOATS';

  return (
    <div className="board-frame">
      <button
        type="button"
        className="board-fullscreen-btn"
        onClick={onToggleFullscreen}
        aria-label={isFullscreen ? 'Exit fullscreen board' : 'View board fullscreen'}
      >
        {isFullscreen ? 'Exit fullscreen' : '⛶ Fullscreen'}
      </button>
      <div className="board-canvas">
        <svg
          className="board-svg"
          viewBox={`0 0 ${VIEWBOX_SIZE} ${VIEWBOX_SIZE}`}
          preserveAspectRatio="xMidYMid meet"
        >
          <rect
            x={SVG_PADDING}
            y={SVG_PADDING}
            width={BOARD_SPAN}
            height={BOARD_SPAN}
            className="board-outer-rect"
          />

          {connections.map(([fromId, toId]) => {
            const from = positionMap.get(fromId);
            const to = positionMap.get(toId);
            if (!from || !to) return null;
            return (
              <line
                key={`${fromId}-${toId}`}
                x1={from.x + SVG_PADDING}
                y1={from.y + SVG_PADDING}
                x2={to.x + SVG_PADDING}
                y2={to.y + SVG_PADDING}
                className="board-line"
              />
            );
          })}

          {(() => {
            const ganj = positionMap.get(treasurePosition);
            if (!ganj) return null;
            return (
              <g>
                <circle
                  cx={ganj.x + SVG_PADDING}
                  cy={ganj.y + SVG_PADDING}
                  r={24}
                  className="ganj-ring"
                />
                <text
                  x={ganj.x + SVG_PADDING}
                  y={ganj.y + SVG_PADDING + 38}
                  textAnchor="middle"
                  className="ganj-label"
                >
                  GANJ
                </text>
              </g>
            );
          })()}

          {positions.map((pos) => (
            <circle
              key={`dot-${pos.id}`}
              cx={pos.x + SVG_PADDING}
              cy={pos.y + SVG_PADDING}
              r={5}
              className="board-node-dot"
            />
          ))}
        </svg>

        {positions.map((pos) => {
          const stack = piecesByPosition.get(pos.id) ?? [];
          const topPiece = stack[0];
          const isSelected = selectedPosition === pos.id;
          const isValidTarget = validSet.has(pos.id);
          const leftPct = ((pos.x + SVG_PADDING) / VIEWBOX_SIZE) * 100;
          const topPct = ((pos.y + SVG_PADDING) / VIEWBOX_SIZE) * 100;

          return (
            <button
              key={pos.id}
              type="button"
              disabled={isFinished || isInteractionDisabled}
              className={`node-button ${isValidTarget ? 'node-valid-target' : ''} ${
                isSelected ? 'node-selected' : ''
              }`}
              style={{ left: `${leftPct}%`, top: `${topPct}%` }}
              onClick={() => onPositionClick(pos.id)}
              aria-label={`Position ${pos.id}${
                topPiece
                  ? ` (${stack.length} ${topPiece.type === 'GOAT' ? 'goat' : 'lion'}${
                      stack.length === 1 ? '' : 's'
                    })`
                  : ''
              }`}
            >
              {isValidTarget && !topPiece && <span className="valid-target-dot" />}
              {topPiece && (
                <GamePiece type={topPiece.type} count={stack.length} selected={isSelected} />
              )}
            </button>
          );
        })}

        {isFinished && (
          <div className="victory-overlay" role="dialog" aria-modal="true" aria-label="Game Over">
            <div className={`victory-window ${goatsWon ? 'victory-goats' : 'victory-lions'}`}>
              <div className="victory-trophy">{goatsWon ? '🏆 🐐' : '🏆 🦁'}</div>
              <p className="victory-kicker">Congratulations!</p>
              <h2 className="victory-title">
                {goatsWon ? 'Goats Won the Game!' : 'Lions Won the Game!'}
              </h2>
              <p className="victory-subtitle">
                {goatsWon
                  ? 'Both lions have been completely blocked.'
                  : 'Fewer than 5 goats remain on the board.'}
              </p>

              <div className="victory-score-box">
                <div className="victory-score-col">
                  <span className="score-label">🐐 Goats</span>
                  <strong className="score-value">{scores.goats}</strong>
                </div>
                <div className="victory-score-divider">vs</div>
                <div className="victory-score-col">
                  <span className="score-label">🦁 Lions</span>
                  <strong className="score-value">{scores.lions}</strong>
                </div>
              </div>

              <div className="victory-stats">
                <span>Remaining Goats: <strong>{remainingGoats}</strong></span>
                <span>Captured: <strong>{gameState.capturedGoats}</strong></span>
              </div>

              <button type="button" className="victory-new-game-btn" onClick={onNewGame}>
                Play New Game
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
