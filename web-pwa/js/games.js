// Hamzyorn Play — All 10 Playable Games (Zero external dependencies, fast on Android phones)
import { DIFFICULTIES, GAME_KEYS } from './config.js';
import { BRAIN_PUZZLES, STARTER_QUESTIONS, WORD_GUESS_ENTRIES } from './starter-content.js';
import { sound } from './sound.js';

export function esc(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function shuffle(arr) {
  const copy = [...arr];
  for (let i = copy.length - 1; i > 0; i -= 1) {
    const j = Math.floor(Math.random() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

function generateMathProblem(diffKey) {
  const rand = (min, max) => Math.floor(Math.random() * (max - min + 1)) + min;
  let a; let b; let c; let answer; let text;
  if (diffKey === 'EASY') {
    const op = rand(0, 1);
    a = rand(3, 22);
    b = rand(2, 18);
    if (op === 0) { answer = a + b; text = `${a} + ${b}`; }
    else { if (a < b) [a, b] = [b, a]; answer = a - b; text = `${a} − ${b}`; }
  } else if (diffKey === 'MEDIUM') {
    const op = rand(0, 2);
    if (op === 0) { a = rand(12, 49); b = rand(11, 45); answer = a + b; text = `${a} + ${b}`; }
    else if (op === 1) { a = rand(25, 89); b = rand(11, a - 1); answer = a - b; text = `${a} − ${b}`; }
    else { a = rand(3, 12); b = rand(3, 12); answer = a * b; text = `${a} × ${b}`; }
  } else {
    const op = rand(0, 3);
    if (op === 0) { a = rand(6, 15); b = rand(4, 12); c = rand(5, 25); answer = a * b + c; text = `${a} × ${b} + ${c}`; }
    else if (op === 1) { b = rand(3, 12); answer = rand(4, 16); a = b * answer; text = `${a} ÷ ${b}`; }
    else if (op === 2) { a = rand(11, 20); b = rand(6, 14); answer = a * b; text = `${a} × ${b}`; }
    else { a = rand(8, 16); b = rand(2, 6); c = rand(1, 5); answer = (a + b) * c; text = `(${a} + ${b}) × ${c}`; }
  }
  const options = new Set([answer]);
  while (options.size < 4) {
    const delta = rand(1, diffKey === 'HARD' ? 14 : 8) * (Math.random() < 0.5 ? -1 : 1);
    const candidate = answer + delta;
    if (candidate >= 0 && candidate !== answer) options.add(candidate);
  }
  return { text, answer, options: shuffle([...options]) };
}

function createSolvableSlidingBoard() {
  const board = [1, 2, 3, 4, 5, 6, 7, 8, 0];
  let empty = 8;
  let last = -1;
  for (let i = 0; i < 42; i += 1) {
    const r = Math.floor(empty / 3);
    const c = empty % 3;
    const neighbors = [];
    if (r > 0) neighbors.push(empty - 3);
    if (r < 2) neighbors.push(empty + 3);
    if (c > 0) neighbors.push(empty - 1);
    if (c < 2) neighbors.push(empty + 1);
    const valid = neighbors.filter((n) => n !== last);
    const pick = valid[Math.floor(Math.random() * valid.length)];
    [board[empty], board[pick]] = [board[pick], board[empty]];
    last = empty;
    empty = pick;
  }
  return board;
}

export class GameRunner {
  constructor(rootEl, { game, difficulty, quizPool, onComplete, onExit }) {
    this.root = rootEl;
    this.game = game;
    this.difficulty = DIFFICULTIES[difficulty] || DIFFICULTIES.EASY;
    this.quizPool = quizPool && quizPool.length ? quizPool : STARTER_QUESTIONS;
    this.onComplete = onComplete;
    this.onExit = onExit;

    this.timerId = null;
    this.timeoutIds = [];
    this.startedAt = Date.now();
    this.finished = false;
    this.score = 0;
    this.correctCount = 0;
    this.totalCount = 0;
    this.streak = 0;
    this.timeLeft = this.difficulty.timeSeconds;

    this.start();
  }

  destroy() {
    if (this.timerId) clearInterval(this.timerId);
    this.timeoutIds.forEach((id) => clearTimeout(id));
    this.timeoutIds = [];
  }

  schedule(fn, ms) {
    const id = setTimeout(() => {
      if (!this.finished) fn();
    }, ms);
    this.timeoutIds.push(id);
    return id;
  }

  start() {
    this.destroy();
    this.startedAt = Date.now();
    this.finished = false;
    this.score = 0;
    this.correctCount = 0;
    this.totalCount = 0;
    this.streak = 0;
    this.timeLeft = this.difficulty.timeSeconds;

    switch (this.game.gameKey) {
      case GAME_KEYS.MATH: this.runMath(); break;
      case GAME_KEYS.WORD_GUESS: this.runWordGuess(); break;
      case GAME_KEYS.MEMORY_MATCH: this.runMemoryMatch(); break;
      case GAME_KEYS.BRAIN_PUZZLE: this.runBrainPuzzle(); break;
      case GAME_KEYS.NUMBER_PUZZLE: this.runNumberPuzzle(); break;
      case GAME_KEYS.REACTION_SPEED: this.runReactionSpeed(); break;
      case GAME_KEYS.GENERAL_KNOWLEDGE:
      case GAME_KEYS.GEOGRAPHY:
      case GAME_KEYS.SCIENCE:
      case GAME_KEYS.VOCABULARY:
      default:
        this.runQuiz(this.game.gameKey);
        break;
    }
  }

  startCountdown(onTick, onEnd) {
    if (this.timerId) clearInterval(this.timerId);
    this.timerId = setInterval(() => {
      this.timeLeft -= 1;
      onTick(Math.max(0, this.timeLeft));
      if (this.timeLeft <= 0) {
        clearInterval(this.timerId);
        this.timerId = null;
        if (!this.finished) onEnd();
      }
    }, 1000);
  }

  renderHeader(extraBadge = '') {
    return `
      <div class="game-play-header">
        <button class="icon-btn" id="g-exit" aria-label="Exit game">✕</button>
        <div class="game-play-meta">
          <div class="game-play-title">${esc(this.game.title)}</div>
          <div class="game-play-sub">${esc(this.difficulty.label)} • ${extraBadge || `Score: <strong id="g-score">${this.score}</strong>`}</div>
        </div>
        <button class="icon-btn" id="g-restart" aria-label="Restart game">↻</button>
      </div>
    `;
  }

  bindHeader() {
    this.root.querySelector('#g-exit')?.addEventListener('click', () => {
      sound.click();
      this.destroy();
      this.onExit();
    });
    this.root.querySelector('#g-restart')?.addEventListener('click', () => {
      sound.click();
      this.start();
    });
  }

  finishGame() {
    if (this.finished) return;
    this.finished = true;
    this.destroy();
    sound.win();

    const durationSeconds = Math.max(1, Math.round((Date.now() - this.startedAt) / 1000));
    const finalScore = Math.max(0, Math.round(this.score * this.difficulty.multiplier));
    const pointsEarned = Math.max(10, finalScore);
    const xpEarned = Math.max(15, Math.round(25 + finalScore * 0.45));

    const result = {
      gameKey: this.game.gameKey,
      gameTitle: this.game.title,
      difficulty: this.difficulty.key,
      score: finalScore,
      pointsEarned,
      xpEarned,
      durationSeconds,
      correctCount: this.correctCount,
      totalCount: this.totalCount
    };

    this.root.innerHTML = `
      <div class="game-result-card">
        <div class="result-badge-ring">🏆</div>
        <h2>Round Complete!</h2>
        <p class="muted">${esc(this.game.title)} • ${esc(this.difficulty.label)}</p>
        <div class="result-stats-grid">
          <div class="result-stat"><div class="stat-val accent">${finalScore}</div><div class="stat-lbl">Final Score</div></div>
          <div class="result-stat"><div class="stat-val mint">+${xpEarned} XP</div><div class="stat-lbl">XP Earned</div></div>
          <div class="result-stat"><div class="stat-val gold">+${pointsEarned}</div><div class="stat-lbl">Points</div></div>
          <div class="result-stat"><div class="stat-val">${durationSeconds}s</div><div class="stat-lbl">Time</div></div>
        </div>
        ${this.totalCount > 0 ? `<p class="muted" style="margin:8px 0">Accuracy: <strong>${this.correctCount}/${this.totalCount}</strong> (${Math.round((this.correctCount / this.totalCount) * 100)}%)</p>` : ''}
        <div id="result-badges-slot"></div>
        <div class="result-status muted" id="result-save-status">Saving score to cloud leaderboard…</div>
        <div class="row-actions" style="margin-top:16px">
          <button class="btn btn-secondary" id="res-back">Back to Arena</button>
          <button class="btn btn-primary" id="res-again">Play Again</button>
        </div>
      </div>
    `;

    this.root.querySelector('#res-back')?.addEventListener('click', () => { sound.click(); this.onExit(); });
    this.root.querySelector('#res-again')?.addEventListener('click', () => { sound.click(); this.start(); });

    Promise.resolve(this.onComplete(result))
      .then((newBadges = []) => {
        const statusEl = this.root.querySelector('#result-save-status');
        if (statusEl) statusEl.textContent = '✓ Score & XP saved to your Hamzyorn Play account.';
        const badgesSlot = this.root.querySelector('#result-badges-slot');
        if (badgesSlot && newBadges.length > 0) {
          badgesSlot.innerHTML = `
            <div class="unlocked-banner">
              <strong>🎉 New Badge${newBadges.length > 1 ? 's' : ''} Unlocked!</strong>
              <div>${newBadges.map((b) => `<span class="chip chip-gold">${esc(b.title)} (+${b.xpReward} XP)</span>`).join(' ')}</div>
            </div>
          `;
        }
      })
      .catch((err) => {
        const statusEl = this.root.querySelector('#result-save-status');
        if (statusEl) statusEl.textContent = `Could not sync online yet: ${err?.message || 'Offline'}`;
      });
  }

  // --- 1. MATH CHALLENGE ---
  runMath() {
    let problem = generateMathProblem(this.difficulty.key);
    let locked = false;

    const draw = () => {
      this.root.innerHTML = `
        ${this.renderHeader(`Time: <strong id="g-time">${this.timeLeft}s</strong> • Score: <strong id="g-score">${this.score}</strong>`)}
        <div class="progress-track"><div class="progress-fill" id="g-bar" style="width:${(this.timeLeft / this.difficulty.timeSeconds) * 100}%"></div></div>
        <div class="game-stage">
          <div class="streak-pill ${this.streak >= 2 ? 'show' : ''}">🔥 ${this.streak}x Streak</div>
          <div class="question-prompt math-prompt">${esc(problem.text)} = ?</div>
          <div class="options-grid">
            ${problem.options.map((opt) => `<button class="option-btn" data-val="${opt}">${opt}</button>`).join('')}
          </div>
          <p class="muted" style="text-align:center;margin-top:12px">Solved: ${this.correctCount} / ${this.totalCount}</p>
        </div>
      `;
      this.bindHeader();
      this.root.querySelectorAll('.option-btn').forEach((btn) => {
        btn.addEventListener('click', () => {
          if (locked) return;
          locked = true;
          const val = Number(btn.dataset.val);
          this.totalCount += 1;
          if (val === problem.answer) {
            sound.correct();
            this.correctCount += 1;
            this.streak += 1;
            this.score += 15 + Math.min(this.streak, 5) * 3;
            btn.classList.add('correct');
          } else {
            sound.wrong();
            this.streak = 0;
            btn.classList.add('wrong');
            this.root.querySelector(`.option-btn[data-val="${problem.answer}"]`)?.classList.add('correct');
          }
          this.schedule(() => {
            locked = false;
            problem = generateMathProblem(this.difficulty.key);
            draw();
          }, 320);
        });
      });
    };

    draw();
    this.startCountdown(
      (t) => {
        const el = this.root.querySelector('#g-time');
        const bar = this.root.querySelector('#g-bar');
        if (el) el.textContent = `${t}s`;
        if (bar) bar.style.width = `${(t / this.difficulty.timeSeconds) * 100}%`;
      },
      () => this.finishGame()
    );
  }

  // --- 2, 8, 9, 10. QUIZ GAMES ---
  runQuiz(categoryKey) {
    let pool = this.quizPool.filter((q) => q.category === categoryKey);
    if (pool.length < 4) pool = STARTER_QUESTIONS.filter((q) => q.category === categoryKey);
    if (!pool.length) pool = this.quizPool;
    const questions = shuffle(pool).slice(0, 8);
    let idx = 0;
    let locked = false;

    const draw = (feedbackHtml = '') => {
      const q = questions[idx];
      if (!q) { this.finishGame(); return; }
      this.root.innerHTML = `
        ${this.renderHeader(`Q ${idx + 1}/${questions.length} • <strong id="g-time">${this.timeLeft}s</strong> • Score: <strong id="g-score">${this.score}</strong>`)}
        <div class="progress-track"><div class="progress-fill" id="g-bar" style="width:${(this.timeLeft / this.difficulty.timeSeconds) * 100}%"></div></div>
        <div class="game-stage">
          <div class="chip chip-blue">${esc(q.subject)} • ${esc(q.difficulty || 'EASY')}</div>
          <div class="question-prompt">${esc(q.prompt)}</div>
          <div class="options-stack">
            ${q.options.map((opt, i) => `<button class="option-btn" data-idx="${i}">${esc(opt)}</button>`).join('')}
          </div>
          ${feedbackHtml}
        </div>
      `;
      this.bindHeader();
      this.root.querySelectorAll('.option-btn').forEach((btn) => {
        btn.addEventListener('click', () => {
          if (locked) return;
          locked = true;
          const pick = Number(btn.dataset.idx);
          const correct = Number(q.correctIndex);
          this.totalCount += 1;
          if (pick === correct) {
            sound.correct();
            this.correctCount += 1;
            this.streak += 1;
            this.score += 20 + Math.min(this.streak, 4) * 5;
            btn.classList.add('correct');
          } else {
            sound.wrong();
            this.streak = 0;
            btn.classList.add('wrong');
            this.root.querySelector(`.option-btn[data-idx="${correct}"]`)?.classList.add('correct');
          }
          const stage = this.root.querySelector('.game-stage');
          if (stage) {
            const box = document.createElement('div');
            box.className = `explain-box ${pick === correct ? 'good' : 'bad'}`;
            box.innerHTML = `<strong>${pick === correct ? '✓ Correct!' : '✗ Not quite'}</strong> ${esc(q.explanation)}`;
            stage.appendChild(box);
          }
          this.schedule(() => {
            locked = false;
            idx += 1;
            if (idx >= questions.length) this.finishGame();
            else draw();
          }, 1150);
        });
      });
    };

    draw();
    this.startCountdown(
      (t) => {
        const el = this.root.querySelector('#g-time');
        const bar = this.root.querySelector('#g-bar');
        if (el) el.textContent = `${t}s`;
        if (bar) bar.style.width = `${(t / this.difficulty.timeSeconds) * 100}%`;
      },
      () => this.finishGame()
    );
  }

  // --- 3. WORD GUESSING GAME ---
  runWordGuess() {
    const rounds = shuffle(WORD_GUESS_ENTRIES).slice(0, 3);
    let roundIdx = 0;
    let guessed = new Set();
    let wrong = 0;
    const maxWrong = 6;
    const alphabet = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('');

    const draw = () => {
      const [word, clue] = rounds[roundIdx];
      const letters = word.split('').map((ch) => (guessed.has(ch) ? ch : '_'));
      const solved = !letters.includes('_');
      const failed = wrong >= maxWrong;

      this.root.innerHTML = `
        ${this.renderHeader(`Word ${roundIdx + 1}/${rounds.length} • Score: <strong id="g-score">${this.score}</strong>`)}
        <div class="game-stage">
          <div class="chip chip-blue">Clue</div>
          <p class="question-prompt" style="font-size:1.05rem">${esc(clue)}</p>
          <div class="lives-row">Lives: ${'❤️'.repeat(Math.max(0, maxWrong - wrong))}${'🖤'.repeat(wrong)}</div>
          <div class="word-slots">${letters.map((ch) => `<span class="word-slot ${ch !== '_' ? 'revealed' : ''}">${ch}</span>`).join('')}</div>
          ${solved ? `<div class="explain-box good"><strong>✓ Solved: ${esc(word)}!</strong></div>` : ''}
          ${failed ? `<div class="explain-box bad"><strong>The word was: ${esc(word)}</strong></div>` : ''}
          <div class="keyboard-grid">
            ${alphabet.map((l) => {
              const used = guessed.has(l);
              const hit = used && word.includes(l);
              const miss = used && !word.includes(l);
              return `<button class="key-btn ${hit ? 'hit' : ''} ${miss ? 'miss' : ''}" data-l="${l}" ${used || solved || failed ? 'disabled' : ''}>${l}</button>`;
            }).join('')}
          </div>
        </div>
      `;
      this.bindHeader();
      if (solved || failed) {
        this.totalCount += 1;
        if (solved) {
          this.correctCount += 1;
          this.score += 35 + (maxWrong - wrong) * 8;
        }
        this.schedule(() => {
          roundIdx += 1;
          if (roundIdx >= rounds.length) this.finishGame();
          else { guessed = new Set(); wrong = 0; draw(); }
        }, 1100);
        return;
      }

      this.root.querySelectorAll('.key-btn').forEach((btn) => {
        btn.addEventListener('click', () => {
          const l = btn.dataset.l;
          guessed.add(l);
          if (word.includes(l)) sound.correct();
          else { sound.wrong(); wrong += 1; }
          draw();
        });
      });
    };
    draw();
  }

  // --- 4. MEMORY MATCHING GAME ---
  runMemoryMatch() {
    const symbols = ['⚡', '🧠', '🚀', '💎', '🌍', '🔥', '🎯', '⭐'];
    const pairs = this.difficulty.key === 'EASY' ? 6 : 8;
    const deck = shuffle([...symbols.slice(0, pairs), ...symbols.slice(0, pairs)])
      .map((sym, i) => ({ id: i, sym, flipped: false, matched: false }));
    let open = [];
    let moves = 0;
    let lock = false;

    const draw = () => {
      const cols = pairs === 6 ? 3 : 4;
      this.root.innerHTML = `
        ${this.renderHeader(`Moves: ${moves} • <strong id="g-time">${this.timeLeft}s</strong>`)}
        <div class="game-stage">
          <div class="memory-grid" style="grid-template-columns:repeat(${cols}, 1fr)">
            ${deck.map((card) => `
              <button class="memory-card ${card.flipped || card.matched ? 'open' : ''} ${card.matched ? 'matched' : ''}" data-id="${card.id}" aria-label="Memory tile">
                <span>${card.flipped || card.matched ? card.sym : '?'}</span>
              </button>
            `).join('')}
          </div>
        </div>
      `;
      this.bindHeader();
      this.root.querySelectorAll('.memory-card').forEach((btn) => {
        btn.addEventListener('click', () => {
          if (lock) return;
          const card = deck[Number(btn.dataset.id)];
          if (!card || card.flipped || card.matched) return;
          sound.click();
          card.flipped = true;
          open.push(card);
          draw();
          if (open.length === 2) {
            moves += 1;
            const [a, b] = open;
            if (a.sym === b.sym) {
              sound.correct();
              a.matched = true;
              b.matched = true;
              this.correctCount += 1;
              this.totalCount = pairs;
              this.score += 20;
              open = [];
              draw();
              if (deck.every((c) => c.matched)) {
                this.score += Math.max(0, 40 - moves);
                this.schedule(() => this.finishGame(), 450);
              }
            } else {
              sound.wrong();
              lock = true;
              this.schedule(() => {
                a.flipped = false;
                b.flipped = false;
                open = [];
                lock = false;
                draw();
              }, 620);
            }
          }
        });
      });
    };

    draw();
    this.startCountdown(
      (t) => {
        const el = this.root.querySelector('#g-time');
        if (el) el.textContent = `${t}s`;
      },
      () => this.finishGame()
    );
  }

  // --- 5. BRAIN PUZZLE GAME ---
  runBrainPuzzle() {
    const items = shuffle(BRAIN_PUZZLES).slice(0, 6);
    let idx = 0;
    let locked = false;

    const draw = () => {
      const p = items[idx];
      if (!p) { this.finishGame(); return; }
      this.root.innerHTML = `
        ${this.renderHeader(`Puzzle ${idx + 1}/${items.length} • <strong id="g-time">${this.timeLeft}s</strong> • Score: <strong id="g-score">${this.score}</strong>`)}
        <div class="game-stage">
          <div class="chip chip-purple">${esc(p.difficulty)} LOGIC</div>
          <div class="question-prompt">${esc(p.prompt)}</div>
          <div class="options-grid">
            ${p.options.map((opt, i) => `<button class="option-btn" data-idx="${i}">${esc(opt)}</button>`).join('')}
          </div>
        </div>
      `;
      this.bindHeader();
      this.root.querySelectorAll('.option-btn').forEach((btn) => {
        btn.addEventListener('click', () => {
          if (locked) return;
          locked = true;
          const pick = Number(btn.dataset.idx);
          this.totalCount += 1;
          if (pick === p.correctIndex) {
            sound.correct();
            this.correctCount += 1;
            this.score += 28;
            btn.classList.add('correct');
          } else {
            sound.wrong();
            btn.classList.add('wrong');
            this.root.querySelector(`.option-btn[data-idx="${p.correctIndex}"]`)?.classList.add('correct');
          }
          const stage = this.root.querySelector('.game-stage');
          if (stage) {
            const box = document.createElement('div');
            box.className = `explain-box ${pick === p.correctIndex ? 'good' : 'bad'}`;
            box.innerHTML = `<strong>${pick === p.correctIndex ? '✓ Brilliant!' : '✗ Logic Hint:'}</strong> ${esc(p.explanation)}`;
            stage.appendChild(box);
          }
          this.schedule(() => {
            locked = false;
            idx += 1;
            if (idx >= items.length) this.finishGame();
            else draw();
          }, 1250);
        });
      });
    };

    draw();
    this.startCountdown(
      (t) => {
        const el = this.root.querySelector('#g-time');
        if (el) el.textContent = `${t}s`;
      },
      () => this.finishGame()
    );
  }

  // --- 6. NUMBER SLIDING PUZZLE ---
  runNumberPuzzle() {
    const board = createSolvableSlidingBoard();
    let moves = 0;

    const isSolved = () => [1, 2, 3, 4, 5, 6, 7, 8, 0].every((v, i) => board[i] === v);

    const draw = () => {
      this.root.innerHTML = `
        ${this.renderHeader(`Moves: ${moves} • <strong id="g-time">${this.timeLeft}s</strong>`)}
        <div class="game-stage">
          <p class="muted" style="text-align:center;margin-bottom:12px">Tap a tile adjacent to the empty slot to arrange 1–8 in order.</p>
          <div class="sliding-grid">
            ${board.map((n, i) => n === 0
              ? `<div class="slide-empty"></div>`
              : `<button class="slide-tile ${n === i + 1 ? 'in-place' : ''}" data-i="${i}">${n}</button>`
            ).join('')}
          </div>
          <div style="text-align:center;margin-top:16px">
            <button class="btn btn-secondary" id="slide-finish">Submit Partial Score</button>
          </div>
        </div>
      `;
      this.bindHeader();
      this.root.querySelector('#slide-finish')?.addEventListener('click', () => {
        const correctPos = board.filter((n, i) => n !== 0 && n === i + 1).length;
        this.score = correctPos * 8;
        this.correctCount = correctPos;
        this.totalCount = 8;
        this.finishGame();
      });
      this.root.querySelectorAll('.slide-tile').forEach((btn) => {
        btn.addEventListener('click', () => {
          const i = Number(btn.dataset.i);
          const empty = board.indexOf(0);
          const dr = Math.abs(Math.floor(i / 3) - Math.floor(empty / 3));
          const dc = Math.abs((i % 3) - (empty % 3));
          if (dr + dc === 1) {
            sound.click();
            [board[i], board[empty]] = [board[empty], board[i]];
            moves += 1;
            if (isSolved()) {
              this.score = Math.max(85, 160 - moves);
              this.correctCount = 8;
              this.totalCount = 8;
              draw();
              this.schedule(() => this.finishGame(), 350);
              return;
            }
            draw();
          }
        });
      });
    };

    draw();
    this.startCountdown(
      (t) => {
        const el = this.root.querySelector('#g-time');
        if (el) el.textContent = `${t}s`;
      },
      () => {
        const correctPos = board.filter((n, i) => n !== 0 && n === i + 1).length;
        this.score = correctPos * 8;
        this.correctCount = correctPos;
        this.totalCount = 8;
        this.finishGame();
      }
    );
  }

  // --- 7. REACTION SPEED GAME ---
  runReactionSpeed() {
    const totalRounds = 5;
    const times = [];
    let phase = 'idle'; // idle | wait | go | tooSoon
    let goTime = 0;

    const triggerWait = () => {
      phase = 'wait';
      draw();
      const delay = 1100 + Math.random() * 2400;
      this.schedule(() => {
        if (phase === 'wait') {
          phase = 'go';
          goTime = performance.now();
          sound.flash();
          draw();
        }
      }, delay);
    };

    const draw = () => {
      const avg = times.length ? Math.round(times.reduce((a, b) => a + b, 0) / times.length) : 0;
      const cls = phase === 'go' ? 'pad-go' : phase === 'wait' ? 'pad-wait' : phase === 'tooSoon' ? 'pad-soon' : 'pad-idle';
      const label = phase === 'go'
        ? 'TAP NOW!'
        : phase === 'wait'
          ? 'Wait for GREEN…'
          : phase === 'tooSoon'
            ? 'Too early! Tap to retry'
            : times.length === 0
              ? 'Tap to Start Round 1'
              : `Last: ${times[times.length - 1]} ms • Tap for Round ${times.length + 1}`;

      this.root.innerHTML = `
        ${this.renderHeader(`Round ${Math.min(times.length + 1, totalRounds)}/${totalRounds}${avg ? ` • Avg: ${avg}ms` : ''}`)}
        <div class="game-stage">
          <button class="reaction-pad ${cls}" id="react-pad">
            <div class="react-icon">${phase === 'go' ? '⚡' : phase === 'wait' ? '👀' : '🎯'}</div>
            <div class="react-label">${label}</div>
          </button>
          <div class="chips-row" style="justify-content:center;margin-top:14px">
            ${times.map((ms, i) => `<span class="chip chip-blue">R${i + 1}: ${ms} ms</span>`).join('')}
          </div>
        </div>
      `;
      this.bindHeader();
      this.root.querySelector('#react-pad')?.addEventListener('pointerdown', () => {
        if (phase === 'idle' || phase === 'tooSoon') {
          sound.click();
          triggerWait();
        } else if (phase === 'wait') {
          sound.wrong();
          this.timeoutIds.forEach((id) => clearTimeout(id));
          this.timeoutIds = [];
          phase = 'tooSoon';
          draw();
        } else if (phase === 'go') {
          const ms = Math.max(90, Math.round(performance.now() - goTime));
          sound.correct();
          times.push(ms);
          if (times.length >= totalRounds) {
            const finalAvg = Math.round(times.reduce((a, b) => a + b, 0) / times.length);
            this.score = Math.max(40, Math.round(250 - Math.max(0, finalAvg - 180) * 0.45));
            this.correctCount = times.length;
            this.totalCount = totalRounds;
            this.finishGame();
          } else {
            phase = 'idle';
            draw();
          }
        }
      });
    };

    draw();
  }
}
