import { useState } from 'react';
import type { GameStatus } from '../../types/game';

interface NewGameButtonProps {
  status: GameStatus;
  onConfirmNewGame: () => void;
}

export function NewGameButton({ status, onConfirmNewGame }: NewGameButtonProps) {
  const [confirmOpen, setConfirmOpen] = useState(false);

  const handleClick = () => {
    if (status === 'PLAYING') {
      setConfirmOpen(true);
    } else {
      onConfirmNewGame();
    }
  };

  return (
    <>
      <button type="button" className="new-game-btn" onClick={handleClick}>
        New Game
      </button>

      {confirmOpen && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal-card">
            <h3>Start a New Game?</h3>
            <p>The current game is still in progress. Restarting will reset the board.</p>
            <div className="modal-actions">
              <button
                type="button"
                className="btn-secondary"
                onClick={() => setConfirmOpen(false)}
              >
                Cancel
              </button>
              <button
                type="button"
                className="btn-primary"
                onClick={() => {
                  setConfirmOpen(false);
                  onConfirmNewGame();
                }}
              >
                Restart
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
