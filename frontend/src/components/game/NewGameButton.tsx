import { useState } from 'react';
import type { AiDifficulty, GameMode, GameSetupOptions, GameStatus, Player } from '../../types/game';

interface NewGameButtonProps {
  status: GameStatus;
  currentOptions: GameSetupOptions;
  onStartGame: (options: GameSetupOptions) => void;
}

export function NewGameButton({ status, currentOptions, onStartGame }: NewGameButtonProps) {
  const [modalOpen, setModalOpen] = useState(false);
  const [mode, setMode] = useState<GameMode>(currentOptions.mode);
  const [humanPlayer, setHumanPlayer] = useState<Player>(currentOptions.humanPlayer);
  const [difficulty, setDifficulty] = useState<AiDifficulty>(currentOptions.difficulty);

  const openModal = () => {
    setMode(currentOptions.mode);
    setHumanPlayer(currentOptions.humanPlayer);
    setDifficulty(currentOptions.difficulty);
    setModalOpen(true);
  };

  const handleStart = () => {
    setModalOpen(false);
    onStartGame({ mode, humanPlayer, difficulty });
  };

  return (
    <>
      <button type="button" className="new-game-btn" onClick={openModal}>
        New Game
      </button>

      {modalOpen && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-label="New Game Setup">
          <div className="modal-card setup-modal">
            <h3>Start New Game</h3>
            {status === 'PLAYING' && (
              <p className="setup-warning">The current game is in progress and will be reset.</p>
            )}

            <div className="setup-group">
              <span className="setup-label">Play Mode</span>
              <div className="segmented-control">
                <button
                  type="button"
                  className={`segment-btn ${mode === 'TWO_PLAYER' ? 'segment-active' : ''}`}
                  onClick={() => setMode('TWO_PLAYER')}
                >
                  👥 2 Players
                </button>
                <button
                  type="button"
                  className={`segment-btn ${mode === 'VS_AI' ? 'segment-active' : ''}`}
                  onClick={() => setMode('VS_AI')}
                >
                  🤖 vs Computer
                </button>
              </div>
            </div>

            {mode === 'VS_AI' && (
              <>
                <div className="setup-group">
                  <span className="setup-label">Choose Your Side</span>
                  <div className="segmented-control">
                    <button
                      type="button"
                      className={`segment-btn ${humanPlayer === 'GOATS' ? 'segment-active' : ''}`}
                      onClick={() => setHumanPlayer('GOATS')}
                    >
                      🐐 Goats
                    </button>
                    <button
                      type="button"
                      className={`segment-btn ${humanPlayer === 'LIONS' ? 'segment-active' : ''}`}
                      onClick={() => setHumanPlayer('LIONS')}
                    >
                      🦁 Lions
                    </button>
                  </div>
                </div>

                <div className="setup-group">
                  <span className="setup-label">Computer Difficulty</span>
                  <div className="segmented-control">
                    {(['EASY', 'MEDIUM', 'HARD'] as AiDifficulty[]).map((level) => (
                      <button
                        key={level}
                        type="button"
                        className={`segment-btn ${difficulty === level ? 'segment-active' : ''}`}
                        onClick={() => setDifficulty(level)}
                      >
                        {level === 'EASY' ? 'Easy' : level === 'MEDIUM' ? 'Medium' : 'Hard'}
                      </button>
                    ))}
                  </div>
                </div>
              </>
            )}

            <div className="modal-actions">
              <button
                type="button"
                className="btn-secondary"
                onClick={() => setModalOpen(false)}
              >
                Cancel
              </button>
              <button type="button" className="btn-primary" onClick={handleStart}>
                Start Game
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
