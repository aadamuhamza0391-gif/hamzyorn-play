// Hamzyorn Play PWA — Main Application Controller
import { APP_CONFIG, DIFFICULTIES, GAME_KEYS } from './config.js';
import { BADGE_DEFINITIONS, STARTER_GAMES, STARTER_LESSONS, STARTER_QUESTIONS, STARTER_COMPETITIONS, STARTER_ANNOUNCEMENTS, SUBJECTS } from './starter-content.js';
import { CA_STARTER_BANK } from './current-affairs-bank.js';
import { sound } from './sound.js';
import {
  subscribeAuth,
  checkRedirectSignIn,
  signInWithGoogle,
  signOutUser,
  ensureUserProfileExists,
  hasAdminRoleInDatabase,
  formatAuthError,
  formatFirestoreError,
  observeUserProfile,
  observeLeaderboard,
  observeUserScores,
  observeUserProgress,
  observeUserAchievements,
  observeGamesCatalog,
  observeLessons,
  observeQuizQuestions,
  observeCompetitions,
  observeAnnouncements,
  observePlatformSettings,
  observeAllUsersAdmin,
  observeAllFeedbackAdmin,
  observeActivityLogsAdmin,
  observeMyVaultRequest,
  observeMyVaultMember,
  observePublishedVaultItems,
  observeAllVaultRequestsAdmin,
  observeAllVaultMembersAdmin,
  observeAllVaultItemsAdmin,
  observeVaultLogsAdmin,
  observePublishedCurrentAffairs,
  observeAllCurrentAffairsAdmin,
  updateProfileDetails,
  updatePrivacyConsent,
  recordGameCompletion,
  recordLessonCompletion,
  submitFeedback,
  deleteCurrentUserAccount
} from './firebase-service.js';
import { GameRunner, esc } from './games.js';
import { CurrentAffairsRunner } from './current-affairs.js';
import { createAdminController } from './admin.js';
import { createVaultController } from './vault.js';

const rootEl = document.getElementById('app-root');
const splashEl = document.getElementById('splash-screen');
const toastEl = document.getElementById('toast');
const offlineEl = document.getElementById('offline-banner');
const modalRoot = document.getElementById('modal-root');

let unsubs = [];
let adminUnsubs = [];
let vaultItemsUnsub = null;
let activeGameRunner = null;
let deferredInstallPrompt = null;
let toastTimer = null;

const state = {
  authReady: false,
  user: null,
  authLoading: false,
  authError: '',
  isAdmin: false,
  profile: null,
  theme: localStorage.getItem('bs_theme') || 'dark',
  route: 'home', // home | games | learn | compete | profile | admin | play | lesson
  searchQuery: '',
  gameCategory: 'All',
  learnSubject: 'All',
  leaderboardPeriod: 'GLOBAL',
  activeGame: null,
  activeDifficulty: 'EASY',
  activeLesson: null,
  lessonPracticeFeedback: null,
  canInstall: false,
  // Live cloud data
  leaderboard: [],
  scores: [],
  progress: [],
  achievements: [],
  cloudGames: [],
  cloudLessons: [],
  cloudQuestions: [],
  cloudCompetitions: [],
  announcements: [],
  settings: null,
  // Admin data
  adminUsers: [],
  adminFeedback: [],
  adminLogs: [],
  // THE VAULT state
  vaultRequest: null,
  vaultMember: null,
  vaultItems: [],
  adminVaultRequests: [],
  adminVaultMembers: [],
  adminVaultItems: [],
  adminVaultLogs: [],
  // Current Affairs Challenge state
  currentAffairsQuestions: [],
  adminCurrentAffairs: []
};

function applyTheme() {
  document.documentElement.setAttribute('data-theme', state.theme);
  const metaTheme = document.querySelector('meta[name="theme-color"]');
  if (metaTheme) metaTheme.setAttribute('content', state.theme === 'dark' ? '#060B18' : '#F2F6FC');
}
applyTheme();

function notify(message, kind = 'info') {
  if (!toastEl) return;
  toastEl.textContent = message;
  toastEl.className = `toast toast-${kind} show`;
  if (toastTimer) clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.remove('show'), 3600);
}

function getEffectiveGames() {
  return state.cloudGames.length
    ? [...state.cloudGames].filter((g) => g.active !== false).sort((a, b) => (a.orderIndex || 0) - (b.orderIndex || 0))
    : STARTER_GAMES;
}

function getEffectiveLessons() {
  return state.cloudLessons.length
    ? [...state.cloudLessons].filter((l) => l.published !== false).sort((a, b) => (a.orderIndex || 0) - (b.orderIndex || 0))
    : STARTER_LESSONS;
}

function getEffectiveQuestions() {
  return state.cloudQuestions.length ? state.cloudQuestions : STARTER_QUESTIONS;
}

function getEffectiveCurrentAffairs() {
  return state.currentAffairsQuestions.length ? state.currentAffairsQuestions : CA_STARTER_BANK;
}

function getEffectiveCompetitions() {
  return state.cloudCompetitions.length ? state.cloudCompetitions.filter((c) => c.active !== false) : STARTER_COMPETITIONS;
}

function getEffectiveAnnouncements() {
  return state.announcements.length ? state.announcements : STARTER_ANNOUNCEMENTS;
}

function cleanupListeners(list) {
  list.forEach((fn) => { try { fn(); } catch { /* noop */ } });
  list.length = 0;
}

function attachUserListeners(uid) {
  cleanupListeners(unsubs);
  const safeErr = (e) => console.warn('Listener warning:', e?.code || e?.message);
  unsubs.push(
    observeUserProfile(uid, (p) => {
      state.profile = p;
      if (p) sound.setEnabled(p.soundEnabled !== false);
      render();
    }, safeErr),
    observeLeaderboard((rows) => { state.leaderboard = rows; if (state.route === 'compete' || state.route === 'home') render(); }, safeErr),
    observeUserScores(uid, (rows) => { state.scores = rows; }, safeErr),
    observeUserProgress(uid, (rows) => { state.progress = rows; if (state.route === 'learn' || state.route === 'home') render(); }, safeErr),
    observeUserAchievements(uid, (rows) => { state.achievements = rows; if (state.route === 'compete' || state.route === 'profile') render(); }, safeErr),
    observeGamesCatalog((rows) => { state.cloudGames = rows; if (state.route === 'home' || state.route === 'games' || state.route === 'admin') render(); }, safeErr),
    observeLessons((rows) => { state.cloudLessons = rows; if (state.route === 'learn' || state.route === 'admin') render(); }, safeErr),
    observeQuizQuestions((rows) => { state.cloudQuestions = rows; if (state.route === 'admin') render(); }, safeErr),
    observeCompetitions((rows) => { state.cloudCompetitions = rows; if (state.route === 'compete' || state.route === 'admin') render(); }, safeErr),
    observeAnnouncements((rows) => { state.announcements = rows; if (state.route === 'home' || state.route === 'admin') render(); }, safeErr),
    observePlatformSettings((s) => { state.settings = s; render(); }, safeErr),
    observeMyVaultRequest(uid, (r) => { state.vaultRequest = r; if (state.route === 'vault') render(); }, safeErr),
    observeMyVaultMember(uid, (m) => {
      state.vaultMember = m;
      syncVaultCatalogueListener();
      if (state.route === 'vault') render();
    }, safeErr),
    observePublishedCurrentAffairs((rows) => { state.currentAffairsQuestions = rows; }, safeErr)
  );
}

function syncVaultCatalogueListener() {
  const allowed = state.isAdmin || state.vaultMember?.status === 'ACTIVE';
  if (!allowed) {
    if (vaultItemsUnsub) { try { vaultItemsUnsub(); } catch { /* noop */ } vaultItemsUnsub = null; }
    state.vaultItems = [];
    return;
  }
  if (!vaultItemsUnsub) {
    vaultItemsUnsub = observePublishedVaultItems(
      (rows) => { state.vaultItems = rows; if (state.route === 'vault') render(); },
      (e) => console.warn('Vault catalogue listener:', e?.code || e?.message)
    );
  }
}

function attachAdminListeners() {
  cleanupListeners(adminUnsubs);
  const safeErr = (e) => console.warn('Admin listener:', e?.code || e?.message);
  adminUnsubs.push(
    observeAllUsersAdmin((rows) => { state.adminUsers = rows; if (state.route === 'admin') render(); }, safeErr),
    observeAllFeedbackAdmin((rows) => { state.adminFeedback = rows; if (state.route === 'admin') render(); }, safeErr),
    observeActivityLogsAdmin((rows) => { state.adminLogs = rows; if (state.route === 'admin') render(); }, safeErr),
    observeAllVaultRequestsAdmin((rows) => { state.adminVaultRequests = rows; if (state.route === 'admin') render(); }, safeErr),
    observeAllVaultMembersAdmin((rows) => { state.adminVaultMembers = rows; if (state.route === 'admin') render(); }, safeErr),
    observeAllVaultItemsAdmin((rows) => { state.adminVaultItems = rows; if (state.route === 'admin') render(); }, safeErr),
    observeVaultLogsAdmin((rows) => { state.adminVaultLogs = rows; if (state.route === 'admin') render(); }, safeErr),
    observeAllCurrentAffairsAdmin((rows) => { state.adminCurrentAffairs = rows; if (state.route === 'admin') render(); }, safeErr)
  );
}

const adminController = createAdminController(() => state, render, notify);
const vaultController = createVaultController(() => state, render, notify, openModal);

function openModal(title, bodyHtml, onBind) {
  modalRoot.innerHTML = `
    <div class="modal-backdrop" id="m-backdrop">
      <div class="modal-card" role="dialog" aria-modal="true" aria-label="${esc(title)}">
        <div class="row-between" style="margin-bottom:12px">
          <h3>${esc(title)}</h3>
          <button class="icon-btn" id="m-close" aria-label="Close dialog">✕</button>
        </div>
        <div class="modal-body">${bodyHtml}</div>
      </div>
    </div>
  `;
  const close = () => { modalRoot.innerHTML = ''; };
  modalRoot.querySelector('#m-close')?.addEventListener('click', close);
  modalRoot.querySelector('#m-backdrop')?.addEventListener('click', (e) => {
    if (e.target.id === 'm-backdrop') close();
  });
  if (onBind) onBind(modalRoot, close);
}

function showLegalModal(type) {
  if (type === 'privacy') {
    openModal('Privacy Policy', `
      <p><strong>${esc(APP_CONFIG.appName)}</strong> by <strong>${esc(APP_CONFIG.developer)}</strong> collects only essential information required to operate your account, sync game scores, track learning progress, display leaderboards, and keep the platform secure.</p>
      <ul class="clean-list">
        <li>Account identity via Google Sign-In (name, email, avatar URL, unique player ID).</li>
        <li>Gameplay scores, quiz accuracy, lesson completion, and unlocked badges.</li>
        <li>Optional activity logs controlled by your <strong>Activity Tracking Consent</strong> toggle in Profile Settings.</li>
        <li>You can permanently delete your account and cloud records at any time from Profile Settings.</li>
      </ul>
    `);
  } else {
    openModal('Terms of Service', `
      <p>Welcome to <strong>${esc(APP_CONFIG.appName)}</strong> (${esc(APP_CONFIG.developer)}). By signing in, you agree to play fairly, respect other learners, and avoid manipulating scores or exploiting platform vulnerabilities.</p>
      <p class="muted">Administrators reserve the right to suspend accounts that violate fair-play or community safety standards. Support: ${esc(state.settings?.supportEmail || APP_CONFIG.supportEmail)}</p>
    `);
  }
}

async function handleInstallClick() {
  if (deferredInstallPrompt) {
    deferredInstallPrompt.prompt();
    const choice = await deferredInstallPrompt.userChoice.catch(() => null);
    if (choice?.outcome === 'accepted') {
      notify('Hamzyorn Play installed to your home screen!', 'success');
      deferredInstallPrompt = null;
      state.canInstall = false;
      render();
    }
    return;
  }
  openModal('Install Hamzyorn Play on Your Phone', `
    <p>Add <strong>Hamzyorn Play</strong> to your home screen for instant full-screen access — no app store required!</p>
    <ul class="clean-list">
      <li><strong>Android (Chrome):</strong> Tap the <strong>⋮ Menu</strong> in the top-right corner, then tap <strong>Install app</strong> or <strong>Add to Home screen</strong>.</li>
      <li><strong>iPhone / iPad (Safari):</strong> Tap the <strong>Share</strong> icon at the bottom, then tap <strong>Add to Home Screen</strong>.</li>
    </ul>
  `);
}

function openGamePreview(game) {
  let pickedDiff = 'EASY';
  openModal(game.title, `
    <div class="chip chip-blue" style="margin-bottom:8px">${esc(game.category)}</div>
    <p>${esc(game.instructions)}</p>
    <p class="muted small" style="margin:12px 0 6px">Choose Difficulty Level</p>
    <div class="row-actions" id="diff-picker">
      ${Object.values(DIFFICULTIES).map((d) => `
        <button class="btn btn-sm ${d.key === pickedDiff ? 'btn-primary' : 'btn-secondary'}" data-diff="${d.key}">
          ${d.label} (${d.multiplier}×)
        </button>
      `).join('')}
    </div>
    <button class="btn btn-primary btn-block" id="launch-game-btn" style="margin-top:16px">▶ Play Now</button>
  `, (mRoot, close) => {
    mRoot.querySelectorAll('[data-diff]').forEach((btn) => {
      btn.addEventListener('click', () => {
        pickedDiff = btn.dataset.diff;
        mRoot.querySelectorAll('[data-diff]').forEach((b) => {
          b.className = `btn btn-sm ${b.dataset.diff === pickedDiff ? 'btn-primary' : 'btn-secondary'}`;
        });
      });
    });
    mRoot.querySelector('#launch-game-btn')?.addEventListener('click', () => {
      sound.click();
      close();
      state.activeGame = game;
      state.activeDifficulty = pickedDiff;
      state.route = 'play';
      render();
    });
  });
}

function renderAuthScreen() {
  return `
    <main class="auth-shell">
      <div class="auth-card">
        <img src="./assets/hero-banner.jpg" alt="Hamzyorn Play gaming and learning arena" class="auth-banner" />
        <div class="auth-body">
          <div class="brand-lockup">
            <img src="./assets/icon-192.png" alt="Hamzyorn Play logo" class="brand-logo-sm" />
            <div>
              <h1>${esc(APP_CONFIG.appName)}</h1>
              <div class="muted small">${esc(APP_CONFIG.motto)} • By ${esc(APP_CONFIG.developer)}</div>
            </div>
          </div>
          <p class="auth-sub">Play 11 skill-building games including Current Affairs Challenge, master 8 educational subjects, and compete on global leaderboards. Sign in to sync your progress across Android and Web.</p>
          ${state.authError ? `<div class="banner banner-error">${esc(state.authError)}</div>` : ''}
          <button class="btn btn-primary btn-block btn-lg" id="btn-google-signin" ${state.authLoading ? 'disabled' : ''}>
            ${state.authLoading ? 'Signing in…' : 'Continue with Google'}
          </button>
          <button class="btn btn-secondary btn-block" id="btn-install-auth" style="margin-top:10px">
            📲 Install Hamzyorn Play App
          </button>
          <div class="legal-links">
            <button class="link-btn" id="auth-privacy">Privacy Policy</button>
            <span>•</span>
            <button class="link-btn" id="auth-terms">Terms of Service</button>
          </div>
        </div>
      </div>
    </main>
  `;
}

function renderHome() {
  const p = state.profile || { displayName: 'Player', xp: 0, level: 1, totalPoints: 0, gamesPlayed: 0, lessonsCompleted: 0, streakDays: 1 };
  const xpInto = (Number(p.xp) || 0) % 250;
  const xpPct = Math.min(100, Math.round((xpInto / 250) * 100));
  const games = getEffectiveGames();
  const featured = games.filter((g) => g.featured).slice(0, 4);
  const anns = getEffectiveAnnouncements();
  const dailyGameKey = state.settings?.dailyChallengeGameKey || 'math_challenge';
  const dailyGame = games.find((g) => g.gameKey === dailyGameKey) || games[0];
  const bonusXp = state.settings?.dailyChallengeBonusXp ?? 120;

  return `
    <div class="page-stack">
      ${state.settings?.maintenanceMode ? `<div class="banner banner-warn">⚠️ Maintenance mode notice is active. Some features may be temporarily updated.</div>` : ''}
      ${state.canInstall ? `
        <div class="install-strip">
          <div><strong>Install Hamzyorn Play</strong><div class="muted small">Launch instantly from your Android home screen</div></div>
          <button class="btn btn-primary btn-sm" id="home-install-btn">Install</button>
        </div>
      ` : ''}

      <section class="hero-card">
        <img src="./assets/hero-banner.jpg" alt="Hamzyorn Play banner" class="hero-img" />
        <div class="hero-overlay">
          <span class="chip chip-blue">LVL ${p.level || 1} • ${p.streakDays || 1}d STREAK</span>
          <h2>Welcome back, ${esc((p.displayName || 'Player').split(' ')[0])}</h2>
          <p class="hero-sub">${esc(state.settings?.welcomeMessage || APP_CONFIG.motto)}</p>
          <div class="xp-bar-wrap">
            <div class="progress-track"><div class="progress-fill" style="width:${xpPct}%"></div></div>
            <div class="muted small">${xpInto}/250 XP to Level ${(Number(p.level) || 1) + 1}</div>
          </div>
        </div>
      </section>

      <div class="stats-grid-4">
        <div class="stat-card"><div class="stat-val accent">${p.totalPoints || 0}</div><div class="stat-lbl">Total Points</div></div>
        <div class="stat-card"><div class="stat-val mint">${p.xp || 0}</div><div class="stat-lbl">XP</div></div>
        <div class="stat-card"><div class="stat-val gold">${p.gamesPlayed || 0}</div><div class="stat-lbl">Games</div></div>
        <div class="stat-card"><div class="stat-val">${p.lessonsCompleted || 0}</div><div class="stat-lbl">Lessons</div></div>
      </div>

      ${dailyGame ? `
        <section class="card daily-card">
          <div class="row-between">
            <div>
              <span class="chip chip-gold">DAILY CHALLENGE • +${bonusXp} XP</span>
              <h3 style="margin-top:6px">${esc(dailyGame.title)}</h3>
              <p class="muted small">${esc(dailyGame.subtitle)}</p>
            </div>
            <button class="btn btn-primary btn-sm" data-play-game="${esc(dailyGame.gameKey)}">Play</button>
          </div>
        </section>
      ` : ''}

      <section>
        <div class="row-between" style="margin-bottom:8px">
          <h3>Featured Games</h3>
          <button class="link-btn" data-nav="games">See all ${games.length} →</button>
        </div>
        <div class="card-grid-2">
          ${featured.map((g) => `
            <button class="game-tile" data-play-game="${esc(g.gameKey)}">
              <div class="chip chip-blue">${esc(g.category)}</div>
              <div class="tile-title">${esc(g.title)}</div>
              <div class="muted small">${esc(g.subtitle)}</div>
            </button>
          `).join('')}
        </div>
      </section>

      ${anns.length ? `
        <section>
          <h3 style="margin-bottom:8px">Announcements</h3>
          <div class="list-stack">
            ${anns.slice(0, 3).map((a) => `
              <div class="card">
                <div class="row-between">
                  <strong>${a.pinned ? '📌 ' : ''}${esc(a.title)}</strong>
                  <span class="chip chip-purple">${esc(a.category || 'NEWS')}</span>
                </div>
                <p class="muted small" style="margin-top:4px">${esc(a.message)}</p>
              </div>
            `).join('')}
          </div>
        </section>
      ` : ''}

      <button class="vault-entry-card" id="home-open-vault">
        <span class="vault-entry-icon">🔒</span>
        <span class="vault-entry-meta">
          <span class="vault-wordmark">THE VAULT</span>
          <span class="vault-sub">Private members library • Approval required (18+)</span>
        </span>
        <span class="vault-badge vault-badge-gold">PRIVATE</span>
      </button>
    </div>
  `;
}

function renderGames() {
  const games = getEffectiveGames();
  const categories = ['All', ...new Set(games.map((g) => g.category))];
  const q = state.searchQuery.trim().toLowerCase();
  const filtered = games.filter((g) =>
    (state.gameCategory === 'All' || g.category === state.gameCategory) &&
    (!q || `${g.title} ${g.subtitle} ${g.category}`.toLowerCase().includes(q))
  );

  return `
    <div class="page-stack">
      <div class="section-header-row">
        <div>
          <h2>Gaming Arena</h2>
          <p class="muted small">${games.length} skill-building games • Easy, Medium & Hard multipliers</p>
        </div>
      </div>
      <input class="input" id="global-search" placeholder="Search games…" value="${esc(state.searchQuery)}" />
      <div class="chip-scroll">
        ${categories.map((c) => `<button class="chip ${state.gameCategory === c ? 'chip-active' : ''}" data-gcat="${esc(c)}">${esc(c)}</button>`).join('')}
      </div>
      <div class="card-grid-2">
        ${filtered.map((g) => `
          <div class="card game-card">
            <div class="row-between">
              <span class="chip chip-blue">${esc(g.category)}</span>
              ${g.hasTimer ? '<span class="muted small">⏱ Timed</span>' : '<span class="muted small">∞ Chill</span>'}
            </div>
            <h3>${esc(g.title)}</h3>
            <p class="muted small">${esc(g.subtitle)}</p>
            <button class="btn btn-primary btn-sm btn-block" data-play-game="${esc(g.gameKey)}">▶ Play</button>
          </div>
        `).join('') || '<div class="card"><p class="muted">No games match your filter.</p></div>'}
      </div>
    </div>
  `;
}

function renderLearn() {
  const lessons = getEffectiveLessons();
  const completedIds = new Set(state.progress.filter((p) => p.completed).map((p) => p.lessonId));
  const subjects = ['All', ...SUBJECTS];
  const filtered = lessons.filter((l) => state.learnSubject === 'All' || l.subject === state.learnSubject);
  const donePct = lessons.length ? Math.round((completedIds.size / lessons.length) * 100) : 0;

  return `
    <div class="page-stack">
      <section class="hero-card hero-compact">
        <img src="./assets/learn-banner.jpg" alt="Hamzyorn Play learning hub" class="hero-img" />
        <div class="hero-overlay">
          <span class="chip chip-mint">${completedIds.size}/${lessons.length} COMPLETED</span>
          <h2>Learning Academy</h2>
          <div class="progress-track" style="margin-top:8px"><div class="progress-fill mint-fill" style="width:${donePct}%"></div></div>
        </div>
      </section>
      <div class="chip-scroll">
        ${subjects.map((s) => `<button class="chip ${state.learnSubject === s ? 'chip-active' : ''}" data-lsubj="${esc(s)}">${esc(s)}</button>`).join('')}
      </div>
      <div class="list-stack">
        ${filtered.map((l) => {
          const done = completedIds.has(l.id);
          return `
            <button class="card lesson-row" data-open-lesson="${esc(l.id)}">
              <div>
                <div class="row-actions" style="gap:6px;margin-bottom:4px">
                  <span class="chip chip-blue">${esc(l.subject)}</span>
                  <span class="chip ${done ? 'chip-mint' : 'chip-gold'}">${done ? '✓ Completed' : `+${l.xpReward || 50} XP`}</span>
                </div>
                <div class="row-title">${esc(l.title)}</div>
                <div class="muted small">${esc(l.summary)} • ${l.durationMinutes || 5} min</div>
              </div>
              <span class="muted">→</span>
            </button>
          `;
        }).join('')}
      </div>
    </div>
  `;
}

function renderLessonDetail() {
  const l = state.activeLesson;
  if (!l) { state.route = 'learn'; return renderLearn(); }
  const done = state.progress.some((p) => p.lessonId === l.id && p.completed);
  const fb = state.lessonPracticeFeedback;

  return `
    <div class="page-stack">
      <button class="btn btn-secondary btn-sm" id="lesson-back">← Back to Lessons</button>
      <div class="card">
        <div class="row-actions" style="gap:6px;margin-bottom:8px">
          <span class="chip chip-blue">${esc(l.subject)}</span>
          <span class="chip chip-purple">${esc(l.difficulty)}</span>
          <span class="chip chip-gold">+${l.xpReward || 50} XP</span>
        </div>
        <h2>${esc(l.title)}</h2>
        <p class="muted" style="margin:6px 0 14px">${esc(l.summary)}</p>
        <div class="lesson-content">${esc(l.content).replace(/\n/g, '<br/>')}</div>
      </div>

      <div class="card">
        <div class="card-title">Practice Check</div>
        <p style="margin:6px 0 10px">${esc(l.practicePrompt)}</p>
        <form id="practice-form" class="form-stack">
          <input class="input" id="practice-input" placeholder="Type your answer…" required />
          <button class="btn btn-secondary" type="submit">Check Answer</button>
        </form>
        ${fb ? `<div class="explain-box ${fb.correct ? 'good' : 'bad'}"><strong>${fb.correct ? '✓ Correct!' : '✗ Keep trying:'}</strong> ${esc(l.explanation)}</div>` : ''}
      </div>

      <button class="btn btn-primary btn-block btn-lg" id="lesson-complete-btn">
        ${done ? '✓ Lesson Completed (Review Saved)' : `Complete Lesson (+${l.xpReward || 50} XP)`}
      </button>
    </div>
  `;
}

function renderCompete() {
  const pKey = state.leaderboardPeriod === 'DAILY' ? 'dailyPoints' : state.leaderboardPeriod === 'WEEKLY' ? 'weeklyPoints' : 'totalPoints';
  const sorted = [...state.leaderboard].sort((a, b) => (Number(b[pKey]) || 0) - (Number(a[pKey]) || 0));
  const comps = getEffectiveCompetitions();
  const unlockedKeys = new Set(state.achievements.map((a) => a.badgeKey || a.id));

  return `
    <div class="page-stack">
      <section class="hero-card hero-compact">
        <img src="./assets/compete-banner.jpg" alt="Hamzyorn Play leaderboard arena" class="hero-img" />
        <div class="hero-overlay">
          <span class="chip chip-gold">SEASON 1 RANKINGS</span>
          <h2>Compete & Climb</h2>
        </div>
      </section>

      <div class="row-actions">
        ${['GLOBAL', 'WEEKLY', 'DAILY'].map((per) => `
          <button class="btn btn-sm ${state.leaderboardPeriod === per ? 'btn-primary' : 'btn-secondary'}" data-lb-period="${per}">
            ${per.charAt(0) + per.slice(1).toLowerCase()}
          </button>
        `).join('')}
      </div>

      <div class="card">
        <div class="card-title">Leaderboard</div>
        ${sorted.length === 0 ? '<p class="muted">Play a game to appear on the live leaderboard!</p>' : `
          <div class="list-stack" style="margin-top:8px">
            ${sorted.slice(0, 20).map((row, idx) => `
              <div class="list-row ${row.userId === state.user?.uid ? 'me-row' : ''}">
                <div class="row-actions" style="gap:10px">
                  <span class="rank-pill ${idx < 3 ? `rank-${idx + 1}` : ''}">#${idx + 1}</span>
                  <div>
                    <div class="row-title">${esc(row.displayName || row.username)}</div>
                    <div class="muted small">Lvl ${row.level || 1} • ${row.gamesPlayed || 0} games</div>
                  </div>
                </div>
                <strong class="accent">${row[pKey] || 0} pts</strong>
              </div>
            `).join('')}
          </div>
        `}
      </div>

      <section>
        <h3 style="margin-bottom:8px">Active Challenges</h3>
        <div class="list-stack">
          ${comps.map((c) => `
            <div class="card row-between">
              <div>
                <span class="chip chip-gold">${esc(c.period)} • +${c.xpReward} XP</span>
                <div class="row-title" style="margin-top:4px">${esc(c.title)}</div>
                <div class="muted small">${esc(c.description)}</div>
              </div>
              <button class="btn btn-primary btn-sm" data-play-game="${esc(c.gameKey)}">Play</button>
            </div>
          `).join('')}
        </div>
      </section>

      <section>
        <h3 style="margin-bottom:8px">Achievement Badges (${unlockedKeys.size}/${BADGE_DEFINITIONS.length})</h3>
        <div class="card-grid-2">
          ${BADGE_DEFINITIONS.map((b) => {
            const earned = unlockedKeys.has(b.key);
            return `
              <div class="card badge-card ${earned ? 'badge-earned' : 'badge-locked'}">
                <div class="row-title">${earned ? '🏅' : '🔒'} ${esc(b.title)}</div>
                <div class="muted small">${esc(b.description)}</div>
                <div class="chip ${earned ? 'chip-mint' : 'chip-blue'}" style="margin-top:6px">+${b.xpReward} XP</div>
              </div>
            `;
          }).join('')}
        </div>
      </section>
    </div>
  `;
}

function renderProfile() {
  const p = state.profile || { displayName: state.user?.displayName || 'Player', username: 'player', uniqueCode: 'HP-000000', email: state.user?.email || '', soundEnabled: true, privacyAccepted: true };
  return `
    <div class="page-stack">
      <div class="card profile-head">
        <div class="avatar-circle">${p.photoUrl ? `<img src="${esc(p.photoUrl)}" alt="Avatar" />` : esc((p.displayName || 'P')[0].toUpperCase())}</div>
        <div>
          <h2>${esc(p.displayName)}</h2>
          <div class="muted small">@${esc(p.username)} • ID: ${esc(p.uniqueCode)}</div>
          <div class="muted small">${esc(p.email || '')}</div>
          ${state.isAdmin ? '<span class="chip chip-gold" style="margin-top:6px">AUTHORIZED ADMIN</span>' : ''}
        </div>
      </div>

      ${state.isAdmin ? `
        <button class="btn btn-primary btn-block" id="open-admin-btn">🛡️ Open Private Admin Console</button>
      ` : ''}

      <form class="card form-stack" id="profile-edit-form">
        <div class="card-title">Account Settings</div>
        <label class="field-lbl">Display Name</label>
        <input class="input" name="displayName" value="${esc(p.displayName)}" required maxlength="60" />
        <label class="field-lbl">Username</label>
        <input class="input" name="username" value="${esc(p.username)}" required minlength="2" maxlength="32" />
        <label class="toggle-row"><input type="checkbox" name="soundEnabled" ${p.soundEnabled !== false ? 'checked' : ''} /><span>Game Sound Effects</span></label>
        <button class="btn btn-primary" type="submit">Save Changes</button>
      </form>

      <div class="card form-stack">
        <div class="card-title">App Preferences & Privacy</div>
        <button class="btn btn-secondary btn-block" id="theme-toggle-btn">
          ${state.theme === 'dark' ? '☀️ Switch to Arctic Light Theme' : '🌙 Switch to Dark Gaming Theme'}
        </button>
        <button class="btn btn-secondary btn-block" id="profile-install-btn">📲 Install Hamzyorn Play on Home Screen</button>
        <label class="toggle-row">
          <input type="checkbox" id="consent-toggle" ${p.privacyAccepted !== false ? 'checked' : ''} />
          <span>Activity Tracking Consent (used only for platform analytics)</span>
        </label>
        <div class="row-actions">
          <button class="link-btn" id="prof-privacy">Privacy Policy</button>
          <button class="link-btn" id="prof-terms">Terms of Service</button>
        </div>
      </div>

      <form class="card form-stack" id="feedback-form">
        <div class="card-title">Send Feedback / Report Issue</div>
        <select class="input" name="category">
          <option value="FEEDBACK">General Feedback</option>
          <option value="BUG">Bug Report</option>
          <option value="CONTENT">Lesson / Quiz Suggestion</option>
          <option value="SUPPORT">Account Support</option>
        </select>
        <textarea class="input" name="message" rows="3" placeholder="Tell us how we can improve Hamzyorn Play…" required minlength="4"></textarea>
        <button class="btn btn-secondary" type="submit">Submit Feedback</button>
      </form>

      <div class="card form-stack">
        <button class="btn btn-secondary btn-block" id="signout-btn">Sign Out</button>
        <button class="btn btn-danger btn-block" id="delete-account-btn">Delete Account & Data</button>
      </div>

      <p class="muted small" style="text-align:center;margin:8px 0">Hamzyorn Play • By ${esc(APP_CONFIG.developer)} • v${esc(APP_CONFIG.version)}</p>
    </div>
  `;
}

function renderShell() {
  if (state.route === 'play' && state.activeGame) {
    return `<main class="main-play" id="game-runner-host"></main>`;
  }
  const navItems = [
    ['home', '🏠', 'Home'],
    ['games', '🎮', 'Games'],
    ['learn', '📚', 'Learn'],
    ['compete', '🏆', 'Compete'],
    ['profile', '👤', 'Profile']
  ];
  let content = '';
  if (state.profile?.status === 'SUSPENDED') {
    content = `
      <div class="card" style="margin:24px auto;max-width:460px;text-align:center">
        <h2>Account Suspended</h2>
        <p class="muted" style="margin:12px 0">Your Hamzyorn Play account has been suspended by an administrator. Contact ${esc(state.settings?.supportEmail || APP_CONFIG.supportEmail)} for assistance.</p>
        <button class="btn btn-secondary" id="suspended-signout">Sign Out</button>
      </div>
    `;
  } else if (state.route === 'home') content = renderHome();
  else if (state.route === 'games') content = renderGames();
  else if (state.route === 'learn') content = renderLearn();
  else if (state.route === 'lesson') content = renderLessonDetail();
  else if (state.route === 'compete') content = renderCompete();
  else if (state.route === 'profile') content = renderProfile();
  else if (state.route === 'vault') content = vaultController.renderHtml();
  else if (state.route === 'admin' && state.isAdmin) content = adminController.renderHtml();
  else content = renderHome();

  return `
    <div class="app-layout">
      <aside class="side-rail" aria-label="Main navigation">
        <div class="rail-brand">
          <img src="./assets/icon-192.png" alt="Hamzyorn Play logo" class="brand-logo-xs" />
          <span>${esc(APP_CONFIG.appName)}</span>
        </div>
        ${navItems.map(([id, icon, label]) => `
          <button class="nav-item ${state.route === id ? 'active' : ''}" data-nav="${id}">
            <span class="nav-icon">${icon}</span><span>${label}</span>
          </button>
        `).join('')}
        ${state.isAdmin ? `<button class="nav-item ${state.route === 'admin' ? 'active' : ''}" data-nav="admin"><span class="nav-icon">🛡️</span><span>Admin</span></button>` : ''}
      </aside>

      <div class="content-column">
        <header class="top-bar">
          <div class="brand-lockup-inline">
            <img src="./assets/icon-192.png" alt="Hamzyorn Play logo" class="brand-logo-xs" />
            <strong>${esc(APP_CONFIG.appName)}</strong>
          </div>
          <div class="top-actions">
            ${state.canInstall ? `<button class="btn btn-primary btn-xs" id="top-install-btn">Install</button>` : ''}
            ${state.isAdmin ? `<button class="icon-btn" id="top-admin-btn" aria-label="Admin Console">🛡️</button>` : ''}
            <button class="icon-btn" id="top-theme-btn" aria-label="Toggle theme">${state.theme === 'dark' ? '☀️' : '🌙'}</button>
          </div>
        </header>
        <main class="main-scroll">${content}</main>
      </div>

      <nav class="bottom-nav" aria-label="Mobile navigation">
        ${navItems.map(([id, icon, label]) => `
          <button class="bnav-item ${state.route === id ? 'active' : ''}" data-nav="${id}">
            <span class="nav-icon">${icon}</span><span class="bnav-lbl">${label}</span>
          </button>
        `).join('')}
      </nav>
    </div>
  `;
}

function render() {
  if (!state.authReady) {
    rootEl.innerHTML = '';
    return;
  }

  if (state.route !== 'play' && activeGameRunner) {
    activeGameRunner.destroy();
    activeGameRunner = null;
  }

  if (!state.user) {
    rootEl.innerHTML = renderAuthScreen();
    rootEl.querySelector('#btn-google-signin')?.addEventListener('click', async () => {
      state.authLoading = true;
      state.authError = '';
      render();
      try {
        await signInWithGoogle();
      } catch (err) {
        state.authError = formatAuthError(err);
      } finally {
        state.authLoading = false;
        render();
      }
    });
    rootEl.querySelector('#btn-install-auth')?.addEventListener('click', handleInstallClick);
    rootEl.querySelector('#auth-privacy')?.addEventListener('click', () => showLegalModal('privacy'));
    rootEl.querySelector('#auth-terms')?.addEventListener('click', () => showLegalModal('terms'));
    return;
  }

  rootEl.innerHTML = renderShell();

  if (state.route === 'play' && state.activeGame) {
    const host = rootEl.querySelector('#game-runner-host');
    if (host) {
      const completeHandler = async (result) => {
        const existingKeys = new Set(state.achievements.map((a) => a.badgeKey || a.id));
        return recordGameCompletion(state.profile || {}, result, existingKeys);
      };
      const exitHandler = () => {
        state.activeGame = null;
        state.route = 'games';
        render();
      };
      if (state.activeGame.gameKey === GAME_KEYS.CURRENT_AFFAIRS) {
        activeGameRunner = new CurrentAffairsRunner(host, {
          initialDifficulty: state.activeDifficulty,
          getQuestionPool: getEffectiveCurrentAffairs,
          onComplete: completeHandler,
          onExit: exitHandler
        });
      } else {
        activeGameRunner = new GameRunner(host, {
          game: state.activeGame,
          difficulty: state.activeDifficulty,
          quizPool: getEffectiveQuestions(),
          onComplete: completeHandler,
          onExit: exitHandler
        });
      }
    }
    return;
  }

  // Global nav bindings
  rootEl.querySelectorAll('[data-nav]').forEach((el) => {
    el.addEventListener('click', () => {
      sound.click();
      state.route = el.dataset.nav;
      window.location.hash = el.dataset.nav;
      render();
    });
  });
  rootEl.querySelector('#top-admin-btn')?.addEventListener('click', () => { state.route = 'admin'; render(); });
  rootEl.querySelector('#open-admin-btn')?.addEventListener('click', () => { state.route = 'admin'; render(); });
  rootEl.querySelector('#top-install-btn')?.addEventListener('click', handleInstallClick);
  rootEl.querySelector('#home-install-btn')?.addEventListener('click', handleInstallClick);
  rootEl.querySelector('#profile-install-btn')?.addEventListener('click', handleInstallClick);
  rootEl.querySelector('#top-theme-btn')?.addEventListener('click', () => {
    state.theme = state.theme === 'dark' ? 'light' : 'dark';
    localStorage.setItem('bs_theme', state.theme);
    applyTheme();
    render();
  });
  rootEl.querySelector('#theme-toggle-btn')?.addEventListener('click', () => {
    state.theme = state.theme === 'dark' ? 'light' : 'dark';
    localStorage.setItem('bs_theme', state.theme);
    applyTheme();
    render();
  });

  // Game launch buttons
  rootEl.querySelectorAll('[data-play-game]').forEach((el) => {
    el.addEventListener('click', () => {
      const game = getEffectiveGames().find((g) => g.gameKey === el.dataset.playGame);
      if (game) openGamePreview(game);
    });
  });

  // Games filters
  rootEl.querySelectorAll('[data-gcat]').forEach((el) => el.addEventListener('click', () => {
    state.gameCategory = el.dataset.gcat;
    render();
  }));
  rootEl.querySelector('#global-search')?.addEventListener('input', (e) => {
    state.searchQuery = e.target.value;
    const pos = e.target.selectionStart;
    render();
    const inp = rootEl.querySelector('#global-search');
    if (inp) { inp.focus(); inp.setSelectionRange(pos, pos); }
  });

  // Learn
  rootEl.querySelectorAll('[data-lsubj]').forEach((el) => el.addEventListener('click', () => {
    state.learnSubject = el.dataset.lsubj;
    render();
  }));
  rootEl.querySelectorAll('[data-open-lesson]').forEach((el) => el.addEventListener('click', () => {
    state.activeLesson = getEffectiveLessons().find((l) => l.id === el.dataset.openLesson) || null;
    state.lessonPracticeFeedback = null;
    state.route = 'lesson';
    render();
  }));
  rootEl.querySelector('#lesson-back')?.addEventListener('click', () => { state.route = 'learn'; render(); });
  rootEl.querySelector('#practice-form')?.addEventListener('submit', (e) => {
    e.preventDefault();
    const ans = (rootEl.querySelector('#practice-input')?.value || '').trim().toLowerCase();
    const expected = (state.activeLesson?.practiceAnswer || '').trim().toLowerCase();
    const correct = ans === expected || expected.includes(ans) && ans.length >= 2;
    if (correct) sound.correct(); else sound.wrong();
    state.lessonPracticeFeedback = { correct };
    render();
  });
  rootEl.querySelector('#lesson-complete-btn')?.addEventListener('click', async () => {
    if (!state.activeLesson) return;
    const already = state.progress.some((p) => p.lessonId === state.activeLesson.id && p.completed);
    const scorePct = state.lessonPracticeFeedback?.correct ? 100 : 80;
    try {
      const existingKeys = new Set(state.achievements.map((a) => a.badgeKey || a.id));
      await recordLessonCompletion(state.profile || {}, state.activeLesson, scorePct, already, existingKeys);
      sound.win();
      notify(already ? 'Lesson progress saved!' : `Lesson completed! +${state.activeLesson.xpReward || 50} XP earned.`, 'success');
      state.route = 'learn';
      render();
    } catch (err) {
      notify(formatFirestoreError(err), 'error');
    }
  });

  // Compete
  rootEl.querySelectorAll('[data-lb-period]').forEach((el) => el.addEventListener('click', () => {
    state.leaderboardPeriod = el.dataset.lbPeriod;
    render();
  }));

  // Profile
  rootEl.querySelector('#profile-edit-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      await updateProfileDetails(fd.get('username'), fd.get('displayName'), fd.get('soundEnabled') === 'on');
      notify('Profile updated!', 'success');
    } catch (err) { notify(formatFirestoreError(err), 'error'); }
  });
  rootEl.querySelector('#consent-toggle')?.addEventListener('change', async (e) => {
    try {
      await updatePrivacyConsent(e.target.checked);
      notify(e.target.checked ? 'Activity tracking enabled.' : 'Activity tracking paused.', 'success');
    } catch (err) { notify(formatFirestoreError(err), 'error'); }
  });
  rootEl.querySelector('#feedback-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      await submitFeedback(state.profile?.username || 'player', fd.get('category'), fd.get('message'));
      e.target.reset();
      notify('Thank you! Your feedback has been sent.', 'success');
    } catch (err) { notify(formatFirestoreError(err), 'error'); }
  });
  rootEl.querySelector('#prof-privacy')?.addEventListener('click', () => showLegalModal('privacy'));
  rootEl.querySelector('#prof-terms')?.addEventListener('click', () => showLegalModal('terms'));
  rootEl.querySelector('#signout-btn')?.addEventListener('click', () => signOutUser());
  rootEl.querySelector('#suspended-signout')?.addEventListener('click', () => signOutUser());
  rootEl.querySelector('#delete-account-btn')?.addEventListener('click', () => {
    openModal('Delete Account & Data?', `
      <p>This permanently deletes your Hamzyorn Play profile, scores, progress, badges, feedback, and login account. This cannot be undone.</p>
      <input class="input" id="confirm-delete-input" placeholder="Type DELETE to confirm" style="margin:12px 0" />
      <button class="btn btn-danger btn-block" id="confirm-delete-btn">Permanently Delete</button>
    `, (mRoot, close) => {
      mRoot.querySelector('#confirm-delete-btn')?.addEventListener('click', async () => {
        const val = (mRoot.querySelector('#confirm-delete-input')?.value || '').trim();
        if (val !== 'DELETE') { notify('Please type DELETE in capital letters to confirm.', 'error'); return; }
        try {
          await deleteCurrentUserAccount();
          close();
          notify('Your account and data have been permanently deleted.', 'success');
        } catch (err) { notify(formatFirestoreError(err), 'error'); }
      });
    });
  });

  // Home Vault entry
  rootEl.querySelector('#home-open-vault')?.addEventListener('click', () => {
    sound.click();
    state.route = 'vault';
    window.location.hash = 'vault';
    render();
  });

  // THE VAULT
  if (state.route === 'vault') {
    vaultController.bindEvents(rootEl, {
      onExit: () => { state.route = 'home'; window.location.hash = 'home'; render(); },
      onManage: () => { adminController.setTab('vault'); state.route = 'admin'; render(); }
    });
  }

  // Admin Console
  if (state.route === 'admin' && state.isAdmin) {
    adminController.bindEvents(rootEl, () => { state.route = 'profile'; render(); });
  }
}

// PWA Install prompt capture
window.addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault();
  deferredInstallPrompt = e;
  state.canInstall = true;
  render();
});
window.addEventListener('appinstalled', () => {
  deferredInstallPrompt = null;
  state.canInstall = false;
  render();
});

// Online/Offline indicator
function updateOnlineBanner() {
  if (!offlineEl) return;
  offlineEl.classList.toggle('show', !navigator.onLine);
}
window.addEventListener('online', updateOnlineBanner);
window.addEventListener('offline', updateOnlineBanner);
updateOnlineBanner();

// Register Service Worker for offline resilience & installability
if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('./sw.js').catch((err) => {
      console.warn('Service worker registration skipped:', err);
    });
  });
}

// Boot & Auth listener
const hashRoute = window.location.hash.replace('#', '');
if (['home', 'games', 'learn', 'compete', 'profile'].includes(hashRoute)) state.route = hashRoute;

checkRedirectSignIn().then((err) => {
  if (err) { state.authError = err; render(); }
});

subscribeAuth(async (user) => {
  state.authReady = true;
  state.user = user;

  if (user) {
    try {
      state.profile = await ensureUserProfileExists();
    } catch (err) {
      console.warn('Profile init error:', err);
      notify(formatFirestoreError(err), 'error');
    }
    state.isAdmin = await hasAdminRoleInDatabase();
    attachUserListeners(user.uid);
    syncVaultCatalogueListener();
    if (state.isAdmin) attachAdminListeners();
  } else {
    cleanupListeners(unsubs);
    cleanupListeners(adminUnsubs);
    if (vaultItemsUnsub) { try { vaultItemsUnsub(); } catch { /* noop */ } vaultItemsUnsub = null; }
    state.profile = null;
    state.isAdmin = false;
    state.vaultRequest = null;
    state.vaultMember = null;
    state.vaultItems = [];
    state.currentAffairsQuestions = [];
    state.adminCurrentAffairs = [];
    state.route = 'home';
  }

  render();
  if (splashEl) {
    setTimeout(() => { splashEl.classList.add('hidden'); }, 450);
  }
});
