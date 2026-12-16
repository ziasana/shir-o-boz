import type { BoardConfig, GameState, Piece, Position } from '../../types/game';
import { GamePiece } from './GamePiece';

interface GameBoardProps {
  boardConfig: BoardConfig;
  gameState: GameState;
  selectedPosition: string | null;
  validDestinations: string[];
  onPositionClick: (positionId: string) => void;
}

const SVG_PADDING = 50;
const BOARD_SPAN = 400;
const VIEWBOX_SIZE = BOARD_SPAN + SVG_PADDING * 2;

export function GameBoard({
  boardConfig,
  gameState,
  selectedPosition,
  validDestinations,
  onPositionClick,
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

  return (
    <div className="board-frame">
      <div className="board-canvas">
        <svg
          className="board-svg"
          viewBox={`0 0 ${VIEWBOX_SIZE} ${VIEWBOX_SIZE}`}
          preserveAspectRatio="xMidYMid meet"
        >
          {/* Board border */}
          <rect
            x={SVG_PADDING}
            y={SVG_PADDING}
            width={BOARD_SPAN}
            height={BOARD_SPAN}
            className="board-outer-rect"
          />

          {/* Connections */}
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

          {/* GANJ highlight */}
          {(() => {
            const ganj = positionMap.get(treasurePosition);
            if (!ganj) return null;
            return (
              <g>
                <circle
                  cx={ganj.x + SVG_PADDING}
                  cy={ganj.y + SVG_PADDING}
                  r={22}
                  className="ganj-ring"
                />
                <text
                  x={ganj.x + SVG_PADDING}
                  y={ganj.y + SVG_PADDING + 34}
                  textAnchor="middle"
                  className="ganj-label"
                >
                  GANJ
                </text>
              </g>
            );
          })()}

          {/* Intersection dots */}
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

        {/* Interactive node buttons overlaid on exact percentage coordinates */}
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
              className={`node-button ${isValidTarget ? 'node-valid-target' : ''} ${
                isSelected ? 'node-selected' : ''
              }`}
              style={{ left: `${leftPct}%`, top: `${topPct}%` }}
              onClick={() => onPositionClick(pos.id)}
              aria-label={`Position ${pos.id}${topPiece ? ` (${topPiece.type})` : ''}`}
            >
              {isValidTarget && !topPiece && <span className="valid-target-dot" />}
              {topPiece && (
                <GamePiece type={topPiece.type} count={stack.length} selected={isSelected} />
              )}
            </button>
          );
        })}
      </div>
    </div>
  );
}
