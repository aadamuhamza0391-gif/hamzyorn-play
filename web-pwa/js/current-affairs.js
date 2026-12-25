// Hamzyorn Play — Current Affairs Challenge Game Controller
// Mirrors CurrentAffairsScreen.kt: Setup, Daily Challenge, 30s per-question timer,
// explanations with verified publication/verification dates & safe HTTPS source links,
// leaderboard/score recording, and achievement badges.

import { DIFFICULTIES, GAME_KEYS } from './config.js';
import {
  CA_CONSTANTS,
  calculateCaFinalPoints,
  calculateCaFinalXp,
  calculateCaQuestionScore,
  isCaOutdated,
  selectCaQuestions,
  todayIsoDate
} from './current-affairs-bank.js';
import { isSafeHttpsUrl } from './firebase-service.js';
import { esc } from './games.js';
import { sound } from './sound.js';

export class CurrentAffairsRunner {
  constructor(hostEl, { initialDifficulty = 'EASY', getQuestionPool, onComplete, onExit }) {
    this.host = hostEl;
    this.getQuestionPool = getQuestionPool;
    this.onComplete = onComplete;
    this.onExit = onExit;

    this.phase = 'setup'; // setup | playing | result
    this.categoryFilter = CA_CONSTANTS.CATEGORY_MIXED;
    this.difficulty = DIFFICULTIES[initialDifficulty] ? initialDifficulty : 'EASY';
    this.questionCount = 10;
    this.isDailyChallenge = false;

    this.questions = [];
    this.index = 0;
    this.timeLeft = CA_CONSTANTS.SECONDS_PER_QUESTION;
    this.timerId = null;
    this.answered = false;
    this.selectedOption = -1;
    this.rawScore = 0;
    this.correctCount = 0;
    this.streak = 0;
    this.bestStreak = 0;
    this.startedAt = 0;
    this.finalResult = null;
    this.unlockedBadges = [];
    this.saving = false;
    this.saveError = '';

    this.render();
  }

  destroy() {
    this.stopTimer();
  }

  stopTimer() {
    if (this.timerId !== null) {
      clearInterval(this.timerId);
      this.timerId = null;
    }
  }

  startTimer() {
    this.stopTimer();
    this.timeLeft = CA_CONSTANTS.SECONDS_PER_QUESTION;
    this.timerId = setInterval(() => {
      if (this.phase !== 'playing' || this.answered) {
        this.stopTimer();
        return;
      }
      this.timeLeft = Math.max(0, this.timeLeft - 1);
      const pill = this.host.querySelector('#ca-timer-val');
      const bar = this.host.querySelector('#ca-timer-bar');
      if (pill) {
        pill.textContent = `${this.timeLeft}s`;
        pill.className = `ca-timer-pill ${this.timeLeft <= 8 ? 'ca-timer-low' : ''}`;
      }
      if (bar) {
        const pct = Math.max(0, Math.min(100, (this.timeLeft / CA_CONSTANTS.SECONDS_PER_QUESTION) * 100));
        bar.style.width = `${pct}%`;
        bar.className = `ca-timer-fill ${this.timeLeft <= 8 ? 'ca-timer-fill-low' : ''}`;
      }
      if (this.timeLeft <= 0) {
        this.handleAnswer(-1, true);
      }
    }, 1000);
  }

  startRound(daily = false) {
    this.isDailyChallenge = daily;
    const pool = this.getQuestionPool();
    this.questions = selectCaQuestions(pool, {
      categoryFilter: daily ? CA_CONSTANTS.CATEGORY_MIXED : this.categoryFilter,
      difficulty: this.difficulty,
      targetCount: daily ? CA_CONSTANTS.DAILY_CHALLENGE_COUNT : this.questionCount,
      isDailyChallenge: daily,
      seedDateIso: todayIsoDate()
    });
    if (!this.questions.length) {
      this.saveError = 'No published Current Affairs questions are available for this selection yet.';
      this.render();
      return;
    }
    this.saveError = '';
    this.phase = 'playing';
    this.index = 0;
    this.answered = false;
    this.selectedOption = -1;
    this.rawScore = 0;
    this.correctCount = 0;
    this.streak = 0;
    this.bestStreak = 0;
    this.finalResult = null;
    this.unlockedBadges = [];
    this.startedAt = Date.now();
    sound.click();
    this.render();
    this.startTimer();
  }

  handleAnswer(optIdx, timedOut = false) {
    if (this.answered || this.phase !== 'playing') return;
    this.stopTimer();
    this.answered = true;
    this.selectedOption = optIdx;
    const q = this.questions[this.index];
    const isCorrect = !timedOut && optIdx === Number(q.correctIndex);

    if (isCorrect) {
      this.streak += 1;
      this.bestStreak = Math.max(this.bestStreak, this.streak);
      this.correctCount += 1;
      this.rawScore += calculateCaQuestionScore(true, this.timeLeft, this.streak);
      sound.correct();
    } else {
      this.streak = 0;
      sound.wrong();
    }
    this.render();
  }

  async nextOrFinish() {
    if (this.index + 1 < this.questions.length) {
      this.index += 1;
      this.answered = false;
      this.selectedOption = -1;
      sound.click();
      this.render();
      this.startTimer();
      return;
    }

    this.stopTimer();
    const diffMeta = DIFFICULTIES[this.difficulty] || DIFFICULTIES.EASY;
    const durationSeconds = Math.max(1, Math.round((Date.now() - this.startedAt) / 1000));
    const pointsEarned = calculateCaFinalPoints(this.rawScore, diffMeta.multiplier, this.isDailyChallenge);
    const xpEarned = calculateCaFinalXp(this.rawScore, diffMeta.multiplier, this.isDailyChallenge);
    const gameTitle = this.isDailyChallenge ? 'Current Affairs Daily' : 'Current Affairs Challenge';

    this.finalResult = {
      gameKey: GAME_KEYS.CURRENT_AFFAIRS,
      gameTitle,
      difficulty: this.difficulty,
      score: this.rawScore,
      pointsEarned,
      xpEarned,
      durationSeconds
    };
    this.phase = 'result';
    this.saving = true;
    this.saveError = '';
    sound.win();
    this.render();

    try {
      const unlocked = await this.onComplete(this.finalResult);
      this.unlockedBadges = Array.isArray(unlocked) ? unlocked : [];
    } catch (err) {
      this.saveError = err?.message || 'Unable to save score right now.';
    } finally {
      this.saving = false;
      this.render();
    }
  }

  renderSetup() {
    const pool = this.getQuestionPool();
    const ngCount = pool.filter((q) => q.category === CA_CONSTANTS.CATEGORY_NIGERIA).length;
    const wdCount = pool.filter((q) => q.category === CA_CONSTANTS.CATEGORY_WORLD).length;
    const categories = [
      [CA_CONSTANTS.CATEGORY_MIXED, `Mixed (${ngCount + wdCount})`],
      [CA_CONSTANTS.CATEGORY_NIGERIA, `Nigeria (${ngCount})`],
      [CA_CONSTANTS.CATEGORY_WORLD, `World (${wdCount})`]
    ];

    return `
      <div class="ca-shell">
        <div class="row-between">
          <button class="btn btn-secondary btn-sm" id="ca-exit">← Exit</button>
          <span class="chip chip-blue">30s / Question</span>
        </div>

        <div class="card ca-hero-card">
          <span class="chip chip-mint">VERIFIED QUESTION BANK</span>
          <h2>Current Affairs Challenge</h2>
          <p class="muted small">Explore Nigerian and World government, economy, education, science, sports, environment, and key events. Every question includes verified dates and an official source link.</p>
        </div>

        <div class="card ca-daily-banner">
          <div class="row-between" style="gap:12px;flex-wrap:wrap">
            <div>
              <span class="chip chip-gold">DAILY CHALLENGE • ${esc(todayIsoDate())}</span>
              <h3 style="margin-top:6px">10 Questions • +${CA_CONSTANTS.DAILY_BONUS_POINTS} Bonus Pts & XP</h3>
              <p class="muted small">Same curated Nigeria & World briefing set for everyone today.</p>
            </div>
            <button class="btn btn-primary" id="ca-start-daily">Start Daily</button>
          </div>
        </div>

        <div class="card form-stack">
          <div class="card-title">Custom Round Setup</div>

          <label class="field-lbl">Category</label>
          <div class="ca-chip-row">
            ${categories.map(([val, label]) => `
              <button type="button" class="chip ${this.categoryFilter === val ? 'chip-active' : ''}" data-ca-cat="${esc(val)}">${esc(label)}</button>
            `).join('')}
          </div>

          <label class="field-lbl">Difficulty (Score Multiplier)</label>
          <div class="ca-chip-row">
            ${Object.values(DIFFICULTIES).map((d) => `
              <button type="button" class="chip ${this.difficulty === d.key ? 'chip-active' : ''}" data-ca-diff="${esc(d.key)}">${esc(d.label)} (${d.multiplier}×)</button>
            `).join('')}
          </div>

          <label class="field-lbl">Game Mode (Questions)</label>
          <div class="ca-chip-row">
            ${CA_CONSTANTS.GAME_MODES.map((cnt) => `
              <button type="button" class="chip ${this.questionCount === cnt ? 'chip-active' : ''}" data-ca-count="${cnt}">${cnt} Questions</button>
            `).join('')}
          </div>

          ${this.saveError ? `<div class="banner banner-error">${esc(this.saveError)}</div>` : ''}
          <button class="btn btn-primary btn-block btn-lg" id="ca-start-custom">▶ Start ${this.questionCount}-Question Round</button>
        </div>

        <div class="card">
          <div class="card-title">Coverage Areas</div>
          <div class="ca-coverage-grid">
            <div>
              <strong>🇳🇬 Nigerian Current Affairs</strong>
              <ul class="clean-list small muted">
                ${CA_CONSTANTS.NIGERIAN_SUBCATEGORIES.map((s) => `<li>${esc(s)}</li>`).join('')}
              </ul>
            </div>
            <div>
              <strong>🌍 World Current Affairs</strong>
              <ul class="clean-list small muted">
                ${CA_CONSTANTS.WORLD_SUBCATEGORIES.map((s) => `<li>${esc(s)}</li>`).join('')}
              </ul>
            </div>
          </div>
        </div>
      </div>
    `;
  }

  renderPlaying() {
    const q = this.questions[this.index];
    const total = this.questions.length;
    const progressPct = Math.round(((this.index + (this.answered ? 1 : 0)) / total) * 100);
    const timerPct = Math.max(0, Math.min(100, (this.timeLeft / CA_CONSTANTS.SECONDS_PER_QUESTION) * 100));
    const isCorrect = this.answered && this.selectedOption === Number(q.correctIndex);
    const outdated = isCaOutdated(q);
    const safeUrl = isSafeHttpsUrl(q.sourceUrl) ? q.sourceUrl : '';

    return `
      <div class="ca-shell">
        <div class="row-between">
          <button class="btn btn-secondary btn-sm" id="ca-quit">← Quit</button>
          <div class="row-actions" style="gap:8px">
            <span class="chip chip-gold">Score ${this.rawScore}</span>
            <span class="ca-timer-pill ${this.timeLeft <= 8 ? 'ca-timer-low' : ''}" id="ca-timer-val">${this.timeLeft}s</span>
          </div>
        </div>

        <div class="ca-progress-row muted small">
          <span>Question ${this.index + 1} of ${total} ${this.isDailyChallenge ? '• Daily' : ''}</span>
          <span>${this.streak >= 2 ? `🔥 ${this.streak} streak` : `${this.difficulty}`}</span>
        </div>
        <div class="progress-track"><div class="progress-fill" style="width:${progressPct}%"></div></div>
        <div class="ca-timer-track"><div class="ca-timer-fill ${this.timeLeft <= 8 ? 'ca-timer-fill-low' : ''}" id="ca-timer-bar" style="width:${timerPct}%"></div></div>

        <div class="card ca-question-card">
          <div class="ca-meta-chips">
            <span class="chip ${q.category === CA_CONSTANTS.CATEGORY_NIGERIA ? 'chip-mint' : 'chip-blue'}">${esc(q.category)}</span>
            <span class="chip chip-purple">${esc(q.subCategory)}</span>
            <span class="chip chip-gold">${esc(q.difficulty)}</span>
            ${q.timeSensitive ? '<span class="chip chip-gold">Time-Sensitive</span>' : '<span class="chip chip-blue">Historical / Core</span>'}
          </div>
          ${outdated ? `<div class="banner banner-warn">⚠️ Flagged for review: last verified on ${esc(q.lastVerifiedDate || 'unknown')}.</div>` : ''}
          <h3 class="ca-prompt">${esc(q.prompt)}</h3>

          <div class="ca-options">
            ${q.options.map((opt, idx) => {
              let cls = 'ca-option';
              if (this.answered) {
                if (idx === Number(q.correctIndex)) cls += ' ca-opt-correct';
                else if (idx === this.selectedOption) cls += ' ca-opt-wrong';
                else cls += ' ca-opt-dim';
              }
              return `
                <button class="${cls}" data-ca-opt="${idx}" ${this.answered ? 'disabled' : ''}>
                  <span class="ca-opt-letter">${String.fromCharCode(65 + idx)}</span>
                  <span class="ca-opt-text">${esc(opt)}</span>
                </button>
              `;
            }).join('')}
          </div>

          ${this.answered ? `
            <div class="explain-box ${isCorrect ? 'good' : 'bad'}">
              <strong>${this.selectedOption === -1 ? '⏱ Time is up!' : isCorrect ? '✓ Correct!' : '✗ Not quite.'}</strong>
              <p style="margin:6px 0 8px">${esc(q.explanation)}</p>
              <div class="ca-source-meta muted small">
                <span>Event/Pub: ${esc(q.publicationDate || '—')}</span>
                <span>• Verified: ${esc(q.lastVerifiedDate || '—')}</span>
                <span>• Source: ${esc(q.sourceName || 'Verified Record')}</span>
              </div>
              ${safeUrl ? `<a class="btn btn-secondary btn-sm ca-source-link" href="${esc(safeUrl)}" target="_blank" rel="noopener noreferrer">Open Official Source ↗</a>` : ''}
            </div>
            <button class="btn btn-primary btn-block btn-lg" id="ca-next">
              ${this.index + 1 < total ? 'Next Question →' : 'View Results 🏆'}
            </button>
          ` : ''}
        </div>
      </div>
    `;
  }

  renderResult() {
    const total = this.questions.length || 1;
    const accuracy = Math.round((this.correctCount / total) * 100);
    const res = this.finalResult || { score: this.rawScore, pointsEarned: 0, xpEarned: 0 };

    return `
      <div class="ca-shell">
        <div class="card ca-result-card">
          <span class="chip chip-gold">${this.isDailyChallenge ? 'DAILY CHALLENGE COMPLETE' : 'CHALLENGE COMPLETE'}</span>
          <h2 style="margin-top:8px">${accuracy >= 80 ? 'Outstanding Briefing!' : accuracy >= 50 ? 'Solid Knowledge!' : 'Keep Reading & Playing!'}</h2>
          <div class="stats-grid-4" style="margin:16px 0">
            <div class="stat-card"><div class="stat-val accent">${res.score}</div><div class="stat-lbl">Raw Score</div></div>
            <div class="stat-card"><div class="stat-val mint">${accuracy}%</div><div class="stat-lbl">${this.correctCount}/${total} Correct</div></div>
            <div class="stat-card"><div class="stat-val gold">+${res.pointsEarned}</div><div class="stat-lbl">Board Pts</div></div>
            <div class="stat-card"><div class="stat-val">+${res.xpEarned}</div><div class="stat-lbl">XP Earned</div></div>
          </div>
          <p class="muted small">Best streak: ${this.bestStreak} • Time: ${res.durationSeconds || 1}s • Difficulty: ${esc(this.difficulty)}</p>
          ${this.saving ? '<p class="muted small" style="margin-top:8px">Saving score to leaderboard…</p>' : ''}
          ${this.saveError ? `<div class="banner banner-error" style="margin-top:8px">${esc(this.saveError)}</div>` : ''}

          ${this.unlockedBadges.length ? `
            <div class="ca-badges-box">
              <strong>🏅 Badges Unlocked!</strong>
              <div class="ca-chip-row" style="justify-content:center;margin-top:8px">
                ${this.unlockedBadges.map((b) => `<span class="chip chip-mint">${esc(b.title)} (+${b.xpReward} XP)</span>`).join('')}
              </div>
            </div>
          ` : ''}

          <div class="row-actions" style="margin-top:16px;justify-content:center;flex-wrap:wrap">
            <button class="btn btn-primary" id="ca-play-again">Play Again</button>
            <button class="btn btn-secondary" id="ca-exit-result">Back to Games</button>
          </div>
        </div>
      </div>
    `;
  }

  render() {
    if (this.phase === 'setup') this.host.innerHTML = this.renderSetup();
    else if (this.phase === 'playing') this.host.innerHTML = this.renderPlaying();
    else this.host.innerHTML = this.renderResult();
    this.bind();
  }

  bind() {
    this.host.querySelector('#ca-exit')?.addEventListener('click', () => { this.stopTimer(); this.onExit(); });
    this.host.querySelector('#ca-quit')?.addEventListener('click', () => { this.stopTimer(); this.onExit(); });
    this.host.querySelector('#ca-exit-result')?.addEventListener('click', () => { this.stopTimer(); this.onExit(); });

    this.host.querySelectorAll('[data-ca-cat]').forEach((el) => {
      el.addEventListener('click', () => { this.categoryFilter = el.dataset.caCat; sound.click(); this.render(); });
    });
    this.host.querySelectorAll('[data-ca-diff]').forEach((el) => {
      el.addEventListener('click', () => { this.difficulty = el.dataset.caDiff; sound.click(); this.render(); });
    });
    this.host.querySelectorAll('[data-ca-count]').forEach((el) => {
      el.addEventListener('click', () => { this.questionCount = Number(el.dataset.caCount) || 10; sound.click(); this.render(); });
    });

    this.host.querySelector('#ca-start-daily')?.addEventListener('click', () => this.startRound(true));
    this.host.querySelector('#ca-start-custom')?.addEventListener('click', () => this.startRound(false));

    this.host.querySelectorAll('[data-ca-opt]').forEach((btn) => {
      btn.addEventListener('click', () => this.handleAnswer(Number(btn.dataset.caOpt), false));
    });
    this.host.querySelector('#ca-next')?.addEventListener('click', () => this.nextOrFinish());
    this.host.querySelector('#ca-play-again')?.addEventListener('click', () => {
      this.phase = 'setup';
      this.saveError = '';
      this.render();
    });
  }
}
