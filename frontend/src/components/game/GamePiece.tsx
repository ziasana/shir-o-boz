import type { PieceType } from '../../types/game';

interface GamePieceProps {
  type: PieceType;
  count: number;
  selected: boolean;
}

export function GamePiece({ type, count, selected }: GamePieceProps) {
  const isLion = type === 'LION';
  const icon = isLion
    ? '/branding/piece-lion.svg'
    : '/branding/piece-goat.svg';

  return (
    <div className={`piece ${isLion ? 'piece-lion' : 'piece-goat'} ${selected ? 'piece-selected' : ''}`}>
      <img className="piece-icon" src={icon} alt="" aria-hidden="true" draggable={false} />
      {count > 1 && <span className="piece-stack-badge">×{count}</span>}
    </div>
  );
}
