import type { PieceType } from '../../types/game';

interface GamePieceProps {
  type: PieceType;
  count: number;
  selected: boolean;
}

export function GamePiece({ type, count, selected }: GamePieceProps) {
  const isLion = type === 'LION';

  return (
    <div className={`piece ${isLion ? 'piece-lion' : 'piece-goat'} ${selected ? 'piece-selected' : ''}`}>
      <span className="piece-icon" aria-label={isLion ? 'Lion' : 'Goat'}>
        {isLion ? '🦁' : '🐐'}
      </span>
      {count > 1 && <span className="piece-stack-badge">×{count}</span>}
    </div>
  );
}
