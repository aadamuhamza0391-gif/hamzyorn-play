// Hamzyorn Play — Private Administrator Control Center (enforced server-side by firestore.rules)
import { APP_CONFIG, GAME_KEYS } from './config.js';
import { SUBJECTS } from './starter-content.js';
import {
  adminSeedStarterContent,
  adminSetUserStatus,
  adminSaveGame,
  adminDeleteGame,
  adminSaveLesson,
  adminDeleteLesson,
  adminSaveQuizQuestion,
  adminDeleteQuizQuestion,
  adminSaveCompetition,
  adminDeleteCompetition,
  adminSaveAnnouncement,
  adminDeleteAnnouncement,
  adminUpdateFeedbackStatus,
  adminSaveSettings,
  adminApproveVaultRequest,
  adminRejectVaultRequest,
  adminRevokeVaultMember,
  adminSaveVaultItem,
  adminDeleteVaultItem,
  adminSaveCurrentAffairsQuestion,
  adminToggleCurrentAffairsPublished,
  adminDeleteCurrentAffairsQuestion,
  adminSeedCurrentAffairsBank,
  isSafeHttpsUrl,
  formatFirestoreError
} from './firebase-service.js';
import { CA_CONSTANTS, isCaOutdated, subCategoriesForCa, todayIsoDate } from './current-affairs-bank.js';
import { esc } from './games.js';

const TABS = [
  ['overview', 'Overview'],
  ['current_affairs', 'Current Affairs'],
  ['vault', 'The Vault'],
  ['users', 'Users'],
  ['games', 'Games'],
  ['lessons', 'Lessons'],
  ['quizzes', 'Quizzes'],
  ['challenges', 'Challenges'],
  ['broadcasts', 'Broadcasts'],
  ['reports', 'Reports'],
  ['settings', 'Settings']
];

export function createAdminController(getState, rerender, notify) {
  let activeTab = 'overview';
  let syncState = { status: 'idle', message: '' };
  let userSearch = '';
  let caFilter = 'ALL'; // ALL | NIGERIA | WORLD | OUTDATED | UNPUBLISHED
  let caEditing = null;
  let caDraftCategory = CA_CONSTANTS.CATEGORY_NIGERIA;
  let caSyncBusy = false;

  async function runSync() {
    syncState = { status: 'syncing', message: 'Checking existing cloud records and syncing missing starter items…' };
    rerender();
    try {
      const res = await adminSeedStarterContent();
      syncState = { status: 'success', message: res.summary };
      notify(res.summary, 'success');
    } catch (err) {
      const msg = formatFirestoreError(err);
      syncState = { status: 'error', message: msg };
      notify(msg, 'error');
    }
    rerender();
  }

  function renderHtml() {
    const s = getState();
    const activeUsers = s.adminUsers.filter((u) => u.status !== 'SUSPENDED').length;
    const totalGamesPlayed = s.adminUsers.reduce((sum, u) => sum + (Number(u.gamesPlayed) || 0), 0);
    const totalLessonsDone = s.adminUsers.reduce((sum, u) => sum + (Number(u.lessonsCompleted) || 0), 0);
    const openReports = s.adminFeedback.filter((f) => f.status === 'OPEN').length;

    return `
      <div class="admin-shell">
        <div class="section-header-row">
          <div>
            <h2>Hamzyorn Play Control Center</h2>
            <p class="muted">Private console • ${esc(APP_CONFIG.developer)}</p>
          </div>
          <button class="btn btn-secondary btn-sm" id="adm-close">← Exit</button>
        </div>

        <div class="chip-scroll">
          ${TABS.map(([id, label]) => `
            <button class="chip ${activeTab === id ? 'chip-active' : ''}" data-adm-tab="${id}">${label}</button>
          `).join('')}
        </div>

        ${activeTab === 'overview' ? `
          <div class="card admin-sync-card">
            <div class="card-title">Cloud Starter Catalog Sync</div>
            <p class="muted">Safely adds missing games, lessons, quizzes, challenges, broadcasts, and default settings without duplicating or overwriting existing records.</p>
            <button class="btn btn-primary" id="adm-sync-btn" ${syncState.status === 'syncing' ? 'disabled' : ''}>
              ${syncState.status === 'syncing' ? '⏳ Syncing to Cloud Database…' : '☁️ Sync Starter Catalog to Cloud Database'}
            </button>
            ${syncState.status === 'success' ? `<div class="banner banner-success">${esc(syncState.message)}</div>` : ''}
            ${syncState.status === 'error' ? `<div class="banner banner-error">${esc(syncState.message)}</div>` : ''}
          </div>

          <div class="stats-grid-4">
            <div class="stat-card"><div class="stat-val accent">${s.adminUsers.length}</div><div class="stat-lbl">Registered Users (${activeUsers} active)</div></div>
            <div class="stat-card"><div class="stat-val mint">${totalGamesPlayed}</div><div class="stat-lbl">Games Played</div></div>
            <div class="stat-card"><div class="stat-val gold">${totalLessonsDone}</div><div class="stat-lbl">Lessons Completed</div></div>
            <div class="stat-card"><div class="stat-val ${openReports ? 'coral' : ''}">${openReports}</div><div class="stat-lbl">Open Reports</div></div>
            <div class="stat-card"><div class="stat-val">${s.cloudGames.length}</div><div class="stat-lbl">Cloud Games</div></div>
            <div class="stat-card"><div class="stat-val">${s.cloudLessons.length}</div><div class="stat-lbl">Cloud Lessons</div></div>
            <div class="stat-card"><div class="stat-val">${s.cloudQuestions.length}</div><div class="stat-lbl">Cloud Quizzes</div></div>
            <div class="stat-card"><div class="stat-val">${s.cloudCompetitions.length}</div><div class="stat-lbl">Challenges</div></div>
          </div>

          <div class="card">
            <div class="card-title">Recent Platform Activity</div>
            ${s.adminLogs.length === 0
              ? '<p class="muted">No activity logs recorded yet.</p>'
              : `<div class="list-stack">${s.adminLogs.slice(0, 15).map((log) => `
                <div class="list-row">
                  <div>
                    <div class="row-title">${esc(log.eventType)} • ${esc(log.username)}</div>
                    <div class="muted small">${esc(log.detail)}</div>
                  </div>
                </div>
              `).join('')}</div>`
            }
          </div>
        ` : ''}

        ${activeTab === 'users' ? `
          <div class="card">
            <input class="input" id="adm-user-search" placeholder="Search users by name, username, or email…" value="${esc(userSearch)}" />
            <div class="list-stack" style="margin-top:12px">
              ${s.adminUsers
                .filter((u) => {
                  const q = userSearch.trim().toLowerCase();
                  if (!q) return true;
                  return [u.displayName, u.username, u.email, u.uniqueCode].some((v) => String(v || '').toLowerCase().includes(q));
                })
                .map((u) => `
                  <div class="list-row">
                    <div>
                      <div class="row-title">${esc(u.displayName || u.username)} <span class="chip ${u.status === 'SUSPENDED' ? 'chip-red' : 'chip-mint'}">${esc(u.status || 'ACTIVE')}</span></div>
                      <div class="muted small">@${esc(u.username)} • ${esc(u.uniqueCode || '')} • ${esc(u.email || '')}</div>
                      <div class="muted small">Lvl ${u.level || 1} • ${u.xp || 0} XP • ${u.gamesPlayed || 0} games • ${u.lessonsCompleted || 0} lessons</div>
                    </div>
                    ${u.role === 'ADMIN' ? '<span class="chip chip-blue">ADMIN</span>' : `
                      <button class="btn btn-sm ${u.status === 'SUSPENDED' ? 'btn-primary' : 'btn-danger'}" data-toggle-user="${esc(u.id)}" data-next-status="${u.status === 'SUSPENDED' ? 'ACTIVE' : 'SUSPENDED'}">
                        ${u.status === 'SUSPENDED' ? 'Reactivate' : 'Suspend'}
                      </button>
                    `}
                  </div>
                `).join('') || '<p class="muted">No matching users.</p>'}
            </div>
          </div>
        ` : ''}

        ${activeTab === 'games' ? `
          <form class="card form-stack" id="adm-game-form">
            <div class="card-title">Add / Update Game</div>
            <input class="input" name="gameKey" placeholder="Game key (e.g. math_challenge)" required />
            <input class="input" name="title" placeholder="Game title" required />
            <input class="input" name="subtitle" placeholder="Short subtitle" required />
            <input class="input" name="category" placeholder="Category (Math, Quiz, Brain...)" required />
            <textarea class="input" name="instructions" rows="2" placeholder="Player instructions" required></textarea>
            <label class="toggle-row"><input type="checkbox" name="active" checked /><span>Active in catalog</span></label>
            <label class="toggle-row"><input type="checkbox" name="featured" /><span>Featured on Home</span></label>
            <button class="btn btn-primary" type="submit">Save Game</button>
          </form>
          <div class="list-stack">
            ${s.cloudGames.map((g) => `
              <div class="card list-row">
                <div>
                  <div class="row-title">${esc(g.title)} <span class="chip chip-blue">${esc(g.category)}</span></div>
                  <div class="muted small">${esc(g.subtitle)} • ${g.active ? 'Active' : 'Hidden'}</div>
                </div>
                <button class="btn btn-danger btn-sm" data-del-game="${esc(g.id)}">Delete</button>
              </div>
            `).join('') || '<p class="muted">No cloud games yet. Use Sync Starter Catalog in Overview.</p>'}
          </div>
        ` : ''}

        ${activeTab === 'lessons' ? `
          <form class="card form-stack" id="adm-lesson-form">
            <div class="card-title">Publish New Lesson</div>
            <select class="input" name="subject">
              ${SUBJECTS.map((subj) => `<option value="${esc(subj)}">${esc(subj)}</option>`).join('')}
            </select>
            <input class="input" name="title" placeholder="Lesson title" required />
            <input class="input" name="summary" placeholder="Short summary" required />
            <textarea class="input" name="content" rows="3" placeholder="Full lesson content" required></textarea>
            <input class="input" name="practicePrompt" placeholder="Practice question prompt" required />
            <input class="input" name="practiceAnswer" placeholder="Expected answer" required />
            <input class="input" name="explanation" placeholder="Explanation" required />
            <button class="btn btn-primary" type="submit">Publish Lesson</button>
          </form>
          <div class="list-stack">
            ${s.cloudLessons.map((l) => `
              <div class="card list-row">
                <div>
                  <div class="row-title">${esc(l.title)}</div>
                  <div class="muted small">${esc(l.subject)} • ${esc(l.difficulty)} • +${l.xpReward || 50} XP</div>
                </div>
                <button class="btn btn-danger btn-sm" data-del-lesson="${esc(l.id)}">Delete</button>
              </div>
            `).join('') || '<p class="muted">No cloud lessons yet.</p>'}
          </div>
        ` : ''}

        ${activeTab === 'quizzes' ? `
          <form class="card form-stack" id="adm-quiz-form">
            <div class="card-title">Add Quiz Question</div>
            <select class="input" name="category">
              <option value="${GAME_KEYS.GENERAL_KNOWLEDGE}">General Knowledge</option>
              <option value="${GAME_KEYS.GEOGRAPHY}">Geography</option>
              <option value="${GAME_KEYS.SCIENCE}">Science</option>
              <option value="${GAME_KEYS.VOCABULARY}">Vocabulary</option>
              <option value="lesson_quiz">Lesson Bonus</option>
            </select>
            <input class="input" name="subject" placeholder="Subject (e.g. Geography)" required />
            <input class="input" name="prompt" placeholder="Question prompt" required />
            <input class="input" name="opt0" placeholder="Option A" required />
            <input class="input" name="opt1" placeholder="Option B" required />
            <input class="input" name="opt2" placeholder="Option C" required />
            <input class="input" name="opt3" placeholder="Option D" required />
            <select class="input" name="correctIndex">
              <option value="0">Correct: Option A</option>
              <option value="1">Correct: Option B</option>
              <option value="2">Correct: Option C</option>
              <option value="3">Correct: Option D</option>
            </select>
            <input class="input" name="explanation" placeholder="Answer explanation" required />
            <button class="btn btn-primary" type="submit">Add Question</button>
          </form>
          <div class="list-stack">
            ${s.cloudQuestions.slice(0, 30).map((q) => `
              <div class="card list-row">
                <div>
                  <div class="row-title">${esc(q.prompt)}</div>
                  <div class="muted small">${esc(q.subject)} • ${esc(q.category)}</div>
                </div>
                <button class="btn btn-danger btn-sm" data-del-quiz="${esc(q.id)}">Delete</button>
              </div>
            `).join('') || '<p class="muted">No cloud quiz questions yet.</p>'}
          </div>
        ` : ''}

        ${activeTab === 'challenges' ? `
          <form class="card form-stack" id="adm-comp-form">
            <div class="card-title">Create Competition / Challenge</div>
            <input class="input" name="title" placeholder="Challenge title" required />
            <textarea class="input" name="description" rows="2" placeholder="Description" required></textarea>
            <select class="input" name="gameKey">
              ${Object.values(GAME_KEYS).map((k) => `<option value="${k}">${k}</option>`).join('')}
            </select>
            <div class="row-actions">
              <input class="input" type="number" name="targetScore" value="100" min="1" placeholder="Target score" />
              <input class="input" type="number" name="xpReward" value="150" min="0" placeholder="XP Reward" />
              <select class="input" name="period"><option>DAILY</option><option selected>WEEKLY</option><option>SPECIAL</option></select>
            </div>
            <button class="btn btn-primary" type="submit">Create Challenge</button>
          </form>
          <div class="list-stack">
            ${s.cloudCompetitions.map((c) => `
              <div class="card list-row">
                <div>
                  <div class="row-title">${esc(c.title)} <span class="chip chip-gold">${esc(c.period)}</span></div>
                  <div class="muted small">Target ${c.targetScore} • +${c.xpReward} XP</div>
                </div>
                <button class="btn btn-danger btn-sm" data-del-comp="${esc(c.id)}">Delete</button>
              </div>
            `).join('') || '<p class="muted">No cloud challenges yet.</p>'}
          </div>
        ` : ''}

        ${activeTab === 'broadcasts' ? `
          <form class="card form-stack" id="adm-ann-form">
            <div class="card-title">Send Announcement</div>
            <input class="input" name="title" placeholder="Announcement title" required />
            <textarea class="input" name="message" rows="3" placeholder="Message to all players" required></textarea>
            <select class="input" name="category"><option>NEWS</option><option>EVENT</option><option>UPDATE</option><option>ALERT</option></select>
            <label class="toggle-row"><input type="checkbox" name="pinned" /><span>Pin to Home screen</span></label>
            <button class="btn btn-primary" type="submit">Publish Broadcast</button>
          </form>
          <div class="list-stack">
            ${s.announcements.map((a) => `
              <div class="card list-row">
                <div>
                  <div class="row-title">${a.pinned ? '📌 ' : ''}${esc(a.title)}</div>
                  <div class="muted small">${esc(a.message)}</div>
                </div>
                <button class="btn btn-danger btn-sm" data-del-ann="${esc(a.id)}">Delete</button>
              </div>
            `).join('') || '<p class="muted">No announcements yet.</p>'}
          </div>
        ` : ''}

        ${activeTab === 'reports' ? `
          <div class="list-stack">
            ${s.adminFeedback.map((f) => `
              <div class="card">
                <div class="row-between">
                  <strong>${esc(f.username)} • ${esc(f.category)}</strong>
                  <span class="chip ${f.status === 'RESOLVED' ? 'chip-mint' : 'chip-gold'}">${esc(f.status)}</span>
                </div>
                <p style="margin:8px 0">${esc(f.message)}</p>
                <div class="row-actions">
                  <button class="btn btn-secondary btn-sm" data-fb-id="${esc(f.id)}" data-fb-status="REVIEWED">Mark Reviewed</button>
                  <button class="btn btn-primary btn-sm" data-fb-id="${esc(f.id)}" data-fb-status="RESOLVED">Resolve</button>
                </div>
              </div>
            `).join('') || '<div class="card"><p class="muted">No reports or feedback submitted yet.</p></div>'}
          </div>
        ` : ''}

        ${activeTab === 'settings' ? `
          <form class="card form-stack" id="adm-settings-form">
            <div class="card-title">Platform Settings</div>
            <label class="field-lbl">Welcome Message</label>
            <input class="input" name="welcomeMessage" value="${esc(s.settings?.welcomeMessage || 'Play. Learn. Compete. Master every challenge.')}" required />
            <label class="field-lbl">Daily Challenge Game</label>
            <select class="input" name="dailyChallengeGameKey">
              ${Object.values(GAME_KEYS).map((k) => `<option value="${k}" ${s.settings?.dailyChallengeGameKey === k ? 'selected' : ''}>${k}</option>`).join('')}
            </select>
            <label class="field-lbl">Daily Bonus XP</label>
            <input class="input" type="number" name="dailyChallengeBonusXp" value="${s.settings?.dailyChallengeBonusXp ?? 120}" min="0" max="5000" />
            <label class="field-lbl">Support Email</label>
            <input class="input" type="email" name="supportEmail" value="${esc(s.settings?.supportEmail || APP_CONFIG.supportEmail)}" required />
            <label class="toggle-row"><input type="checkbox" name="maintenanceMode" ${s.settings?.maintenanceMode ? 'checked' : ''} /><span>Maintenance mode notice</span></label>
            <button class="btn btn-primary" type="submit">Save Settings</button>
          </form>
        ` : ''}

        ${activeTab === 'vault' ? `
          <div class="card">
            <div class="card-title">The Vault — Access Requests (${s.adminVaultRequests.filter((r) => r.status === 'PENDING').length} pending)</div>
            <div class="list-stack" style="margin-top:8px">
              ${s.adminVaultRequests.map((r) => `
                <div class="list-row" style="flex-wrap:wrap;gap:8px">
                  <div>
                    <div class="row-title">${esc(r.displayName)} <span class="chip ${r.status === 'APPROVED' ? 'chip-mint' : r.status === 'PENDING' ? 'chip-gold' : 'chip-coral'}">${esc(r.status)}</span></div>
                    <div class="muted small">${esc(r.email || '')} • Birth year: ${Number(r.birthYear) || '—'} • 18+: ${r.adultConfirmed ? 'Yes' : 'No'}</div>
                    ${r.note ? `<div class="muted small">"${esc(r.note)}"</div>` : ''}
                  </div>
                  ${(r.status === 'PENDING' || r.status === 'REJECTED') ? `
                    <div class="row-actions">
                      <button class="btn btn-primary btn-sm" data-vault-approve="${esc(r.userId)}">Approve</button>
                      ${r.status === 'PENDING' ? `<button class="btn btn-danger btn-sm" data-vault-reject="${esc(r.userId)}">Reject</button>` : ''}
                    </div>
                  ` : ''}
                </div>
              `).join('') || '<p class="muted">No Vault access requests yet.</p>'}
            </div>
          </div>

          <div class="card">
            <div class="card-title">Approved Members (${s.adminVaultMembers.filter((m) => m.status === 'ACTIVE').length} active)</div>
            <div class="list-stack" style="margin-top:8px">
              ${s.adminVaultMembers.map((m) => `
                <div class="list-row">
                  <div>
                    <div class="row-title">${esc(m.displayName)} <span class="chip ${m.status === 'ACTIVE' ? 'chip-mint' : 'chip-coral'}">${esc(m.status)}</span></div>
                    <div class="muted small">${esc(m.email || '')} • By ${esc(m.approvedBy || '')}</div>
                  </div>
                  ${m.status === 'ACTIVE' ? `<button class="btn btn-danger btn-sm" data-vault-revoke="${esc(m.userId)}" data-vault-name="${esc(m.displayName)}">Revoke</button>` : ''}
                </div>
              `).join('') || '<p class="muted">No approved members yet.</p>'}
            </div>
          </div>

          <form class="card form-stack" id="adm-vault-item-form">
            <div class="card-title">Add Licensed Video Title</div>
            <input class="input" name="title" placeholder="Title" required />
            <textarea class="input" name="description" rows="2" placeholder="Description" required></textarea>
            <div class="row-actions">
              <input class="input" name="category" placeholder="Category (e.g. Documentary)" value="Documentary" style="flex:1" />
              <input class="input" name="durationMinutes" type="number" min="1" max="600" value="10" style="width:96px" />
            </div>
            <input class="input" name="videoUrl" type="url" placeholder="Authorized HTTPS Video URL (https://...)" required />
            <input class="input" name="thumbnailUrl" type="url" placeholder="Optional HTTPS Thumbnail URL" />
            <select class="input" name="ageRating"><option>PG-13</option><option>18+ Licensed</option></select>
            <label class="toggle-row"><input type="checkbox" name="published" checked /><span>Published to approved members</span></label>
            <label class="toggle-row"><input type="checkbox" name="licenseConfirmed" required /><span>I confirm copyright/license permission for this video.</span></label>
            <button class="btn btn-primary" type="submit">Add to The Vault</button>
          </form>

          <div class="card">
            <div class="card-title">Vault Catalogue (${s.adminVaultItems.length})</div>
            <div class="list-stack" style="margin-top:8px">
              ${s.adminVaultItems.map((it) => `
                <div class="list-row">
                  <div>
                    <div class="row-title">${esc(it.title)} <span class="chip ${it.published ? 'chip-mint' : 'chip-gold'}">${it.published ? 'Published' : 'Draft'}</span></div>
                    <div class="muted small">${esc(it.category)} • ${Number(it.durationMinutes) || 1} min • ${esc(it.ageRating)}</div>
                  </div>
                  <button class="btn btn-danger btn-sm" data-vault-del="${esc(it.id)}" data-vault-title="${esc(it.title)}">Delete</button>
                </div>
              `).join('') || '<p class="muted">No Vault titles added yet.</p>'}
            </div>
          </div>

          <div class="card">
            <div class="card-title">Vault Audit Log (${s.adminVaultLogs.length})</div>
            <div class="list-stack" style="margin-top:8px">
              ${s.adminVaultLogs.slice(0, 20).map((log) => `
                <div class="list-row">
                  <div>
                    <div class="row-title">${esc(log.eventType)} • ${esc(log.username)}</div>
                    <div class="muted small">${esc(log.detail)}</div>
                  </div>
                </div>
              `).join('') || '<p class="muted">No Vault activity logged yet.</p>'}
            </div>
          </div>
        ` : ''}

        ${activeTab === 'current_affairs' ? (() => {
          const allCa = s.adminCurrentAffairs || [];
          const outdatedCount = allCa.filter((q) => isCaOutdated(q)).length;
          const filteredCa = allCa.filter((q) => {
            if (caFilter === 'NIGERIA') return q.category === CA_CONSTANTS.CATEGORY_NIGERIA;
            if (caFilter === 'WORLD') return q.category === CA_CONSTANTS.CATEGORY_WORLD;
            if (caFilter === 'OUTDATED') return isCaOutdated(q);
            if (caFilter === 'UNPUBLISHED') return !q.published;
            return true;
          });
          const e = caEditing;
          const catVal = e?.category || caDraftCategory;
          const subs = subCategoriesForCa(catVal);
          const today = todayIsoDate();
          const filters = [
            ['ALL', `All (${allCa.length})`],
            ['NIGERIA', 'Nigeria'],
            ['WORLD', 'World'],
            ['OUTDATED', `Needs Review (${outdatedCount})`],
            ['UNPUBLISHED', 'Unpublished']
          ];
          return `
            <div class="card">
              <div class="row-between" style="flex-wrap:wrap;gap:8px">
                <div>
                  <div class="card-title">Current Affairs Question Bank</div>
                  <p class="muted small">Verified Nigerian & World questions • Time-sensitive items auto-flag after ${CA_CONSTANTS.OUTDATED_DAYS_THRESHOLD} days.</p>
                </div>
                <button class="btn btn-primary btn-sm" id="adm-ca-sync" ${caSyncBusy ? 'disabled' : ''}>
                  ${caSyncBusy ? '⏳ Syncing…' : '☁️ Sync Starter Bank (60)'}
                </button>
              </div>
              ${outdatedCount > 0 ? `<div class="banner banner-warn" style="margin-top:10px">⚠️ ${outdatedCount} time-sensitive question(s) are older than ${CA_CONSTANTS.OUTDATED_DAYS_THRESHOLD} days or missing a verification date and need review.</div>` : ''}
              <div class="chip-scroll" style="margin-top:10px">
                ${filters.map(([id, label]) => `
                  <button type="button" class="chip ${caFilter === id ? 'chip-active' : ''}" data-ca-adm-filter="${id}">${label}</button>
                `).join('')}
              </div>
            </div>

            <form class="card form-stack" id="adm-ca-form">
              <div class="row-between">
                <div class="card-title">${e ? 'Edit Current Affairs Question' : 'Add Current Affairs Question'}</div>
                ${e ? '<button type="button" class="btn btn-secondary btn-sm" id="adm-ca-cancel-edit">Cancel Edit</button>' : ''}
              </div>
              <div class="row-actions" style="flex-wrap:wrap">
                <select class="input" name="category" id="adm-ca-category" style="flex:1;min-width:180px">
                  <option value="${esc(CA_CONSTANTS.CATEGORY_NIGERIA)}" ${catVal === CA_CONSTANTS.CATEGORY_NIGERIA ? 'selected' : ''}>${esc(CA_CONSTANTS.CATEGORY_NIGERIA)}</option>
                  <option value="${esc(CA_CONSTANTS.CATEGORY_WORLD)}" ${catVal === CA_CONSTANTS.CATEGORY_WORLD ? 'selected' : ''}>${esc(CA_CONSTANTS.CATEGORY_WORLD)}</option>
                </select>
                <select class="input" name="subCategory" id="adm-ca-sub" style="flex:1;min-width:180px">
                  ${subs.map((sub) => `<option value="${esc(sub)}" ${e?.subCategory === sub ? 'selected' : ''}>${esc(sub)}</option>`).join('')}
                </select>
                <select class="input" name="difficulty" style="width:130px">
                  ${['EASY', 'MEDIUM', 'HARD'].map((d) => `<option value="${d}" ${(e?.difficulty || 'EASY') === d ? 'selected' : ''}>${d}</option>`).join('')}
                </select>
              </div>
              <textarea class="input" name="prompt" rows="2" placeholder="Factual question prompt…" required>${esc(e?.prompt || '')}</textarea>
              <div class="card-grid-2">
                <input class="input" name="opt0" placeholder="Option A" value="${esc(e?.options?.[0] || '')}" required />
                <input class="input" name="opt1" placeholder="Option B" value="${esc(e?.options?.[1] || '')}" required />
                <input class="input" name="opt2" placeholder="Option C" value="${esc(e?.options?.[2] || '')}" required />
                <input class="input" name="opt3" placeholder="Option D" value="${esc(e?.options?.[3] || '')}" required />
              </div>
              <select class="input" name="correctIndex">
                ${[0, 1, 2, 3].map((idx) => `<option value="${idx}" ${Number(e?.correctIndex || 0) === idx ? 'selected' : ''}>Correct: Option ${String.fromCharCode(65 + idx)}</option>`).join('')}
              </select>
              <textarea class="input" name="explanation" rows="2" placeholder="Correct-answer explanation" required>${esc(e?.explanation || '')}</textarea>
              <div class="card-grid-2">
                <div>
                  <label class="field-lbl">Event / Publication Date</label>
                  <input class="input" type="date" name="publicationDate" value="${esc(e?.publicationDate || today)}" required />
                </div>
                <div>
                  <label class="field-lbl">Last Verified Date</label>
                  <input class="input" type="date" name="lastVerifiedDate" value="${esc(e?.lastVerifiedDate || today)}" required />
                </div>
              </div>
              <input class="input" name="sourceName" placeholder="Reliable source name (e.g. CBN, UN, WHO, NASA)" value="${esc(e?.sourceName || '')}" required />
              <input class="input" name="sourceUrl" type="url" placeholder="Official HTTPS source URL (https://...)" value="${esc(e?.sourceUrl || '')}" required />
              <label class="toggle-row"><input type="checkbox" name="timeSensitive" ${e?.timeSensitive ? 'checked' : ''} /><span>Time-sensitive (auto-flag after ${CA_CONSTANTS.OUTDATED_DAYS_THRESHOLD} days without re-verification)</span></label>
              <label class="toggle-row"><input type="checkbox" name="published" ${e ? (e.published ? 'checked' : '') : 'checked'} /><span>Published to players</span></label>
              <button class="btn btn-primary" type="submit">${e ? 'Update Question' : 'Add Question'}</button>
            </form>

            <div class="list-stack">
              ${filteredCa.map((q) => {
                const flagged = isCaOutdated(q);
                const safeUrl = isSafeHttpsUrl(q.sourceUrl) ? q.sourceUrl : '';
                return `
                  <div class="card">
                    <div class="ca-meta-chips" style="margin-bottom:6px">
                      <span class="chip ${q.category === CA_CONSTANTS.CATEGORY_NIGERIA ? 'chip-mint' : 'chip-blue'}">${esc(q.category === CA_CONSTANTS.CATEGORY_NIGERIA ? 'Nigeria' : 'World')}</span>
                      <span class="chip chip-purple">${esc(q.subCategory)}</span>
                      <span class="chip chip-gold">${esc(q.difficulty)}</span>
                      <span class="chip ${q.published ? 'chip-mint' : 'chip-coral'}">${q.published ? 'Published' : 'Hidden'}</span>
                      ${flagged ? '<span class="chip chip-coral">Needs Review</span>' : ''}
                    </div>
                    <div class="row-title">${esc(q.prompt)}</div>
                    <div class="muted small" style="margin:4px 0">Pub: ${esc(q.publicationDate)} • Verified: ${esc(q.lastVerifiedDate)} • ${esc(q.sourceName)} ${safeUrl ? `• <a href="${esc(safeUrl)}" target="_blank" rel="noopener noreferrer" class="ca-inline-link">Source ↗</a>` : ''}</div>
                    <div class="row-actions" style="margin-top:8px;flex-wrap:wrap">
                      <button class="btn btn-secondary btn-sm" data-ca-edit="${esc(q.id)}">Edit</button>
                      <button class="btn btn-secondary btn-sm" data-ca-toggle-pub="${esc(q.id)}" data-ca-next-pub="${q.published ? '0' : '1'}">${q.published ? 'Unpublish' : 'Publish'}</button>
                      <button class="btn btn-danger btn-sm" data-ca-del="${esc(q.id)}">Delete</button>
                    </div>
                  </div>
                `;
              }).join('') || '<div class="card"><p class="muted">No questions match this filter. Click "Sync Starter Bank (60)" above or add a question.</p></div>'}
            </div>
          `;
        })() : ''}
      </div>
    `;
  }

  function bindEvents(root, onClose) {
    root.querySelector('#adm-close')?.addEventListener('click', onClose);
    root.querySelectorAll('[data-adm-tab]').forEach((el) => {
      el.addEventListener('click', () => { activeTab = el.dataset.admTab; rerender(); });
    });
    root.querySelector('#adm-sync-btn')?.addEventListener('click', runSync);
    root.querySelector('#adm-user-search')?.addEventListener('input', (e) => {
      userSearch = e.target.value;
      const pos = e.target.selectionStart;
      rerender();
      const input = root.querySelector('#adm-user-search');
      if (input) { input.focus(); input.setSelectionRange(pos, pos); }
    });

    root.querySelectorAll('[data-toggle-user]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        try {
          await adminSetUserStatus(btn.dataset.toggleUser, btn.dataset.nextStatus);
          notify(`Account status updated to ${btn.dataset.nextStatus}.`, 'success');
        } catch (err) { notify(formatFirestoreError(err), 'error'); }
      });
    });

    root.querySelector('#adm-game-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await adminSaveGame({
          gameKey: fd.get('gameKey'), title: fd.get('title'), subtitle: fd.get('subtitle'),
          category: fd.get('category'), instructions: fd.get('instructions'),
          active: fd.get('active') === 'on', featured: fd.get('featured') === 'on',
          hasTimer: true, orderIndex: 20
        });
        e.target.reset();
        notify('Game saved to Firestore.', 'success');
      } catch (err) { notify(formatFirestoreError(err), 'error'); }
    });
    root.querySelectorAll('[data-del-game]').forEach((b) => b.addEventListener('click', async () => {
      try { await adminDeleteGame(b.dataset.delGame); notify('Game deleted.', 'success'); }
      catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));

    root.querySelector('#adm-lesson-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await adminSaveLesson({
          subject: fd.get('subject'), title: fd.get('title'), summary: fd.get('summary'),
          content: fd.get('content'), practicePrompt: fd.get('practicePrompt'),
          practiceAnswer: fd.get('practiceAnswer'), explanation: fd.get('explanation'),
          difficulty: 'INTERMEDIATE', durationMinutes: 6, xpReward: 60, published: true, orderIndex: 5
        });
        e.target.reset();
        notify('Lesson published.', 'success');
      } catch (err) { notify(formatFirestoreError(err), 'error'); }
    });
    root.querySelectorAll('[data-del-lesson]').forEach((b) => b.addEventListener('click', async () => {
      try { await adminDeleteLesson(b.dataset.delLesson); notify('Lesson deleted.', 'success'); }
      catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));

    root.querySelector('#adm-quiz-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await adminSaveQuizQuestion({
          category: fd.get('category'), subject: fd.get('subject'), prompt: fd.get('prompt'),
          options: [fd.get('opt0'), fd.get('opt1'), fd.get('opt2'), fd.get('opt3')],
          correctIndex: Number(fd.get('correctIndex')), explanation: fd.get('explanation'), difficulty: 'MEDIUM'
        });
        e.target.reset();
        notify('Quiz question added.', 'success');
      } catch (err) { notify(formatFirestoreError(err), 'error'); }
    });
    root.querySelectorAll('[data-del-quiz]').forEach((b) => b.addEventListener('click', async () => {
      try { await adminDeleteQuizQuestion(b.dataset.delQuiz); notify('Question deleted.', 'success'); }
      catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));

    root.querySelector('#adm-comp-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await adminSaveCompetition({
          title: fd.get('title'), description: fd.get('description'), gameKey: fd.get('gameKey'),
          targetScore: Number(fd.get('targetScore')), xpReward: Number(fd.get('xpReward')),
          period: fd.get('period'), active: true
        });
        e.target.reset();
        notify('Challenge created.', 'success');
      } catch (err) { notify(formatFirestoreError(err), 'error'); }
    });
    root.querySelectorAll('[data-del-comp]').forEach((b) => b.addEventListener('click', async () => {
      try { await adminDeleteCompetition(b.dataset.delComp); notify('Challenge deleted.', 'success'); }
      catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));

    root.querySelector('#adm-ann-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await adminSaveAnnouncement({
          title: fd.get('title'), message: fd.get('message'),
          category: fd.get('category'), pinned: fd.get('pinned') === 'on'
        });
        e.target.reset();
        notify('Announcement published.', 'success');
      } catch (err) { notify(formatFirestoreError(err), 'error'); }
    });
    root.querySelectorAll('[data-del-ann]').forEach((b) => b.addEventListener('click', async () => {
      try { await adminDeleteAnnouncement(b.dataset.delAnn); notify('Announcement deleted.', 'success'); }
      catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));

    root.querySelectorAll('[data-fb-id]').forEach((b) => b.addEventListener('click', async () => {
      try { await adminUpdateFeedbackStatus(b.dataset.fbId, b.dataset.fbStatus); notify('Report status updated.', 'success'); }
      catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));

    root.querySelector('#adm-settings-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await adminSaveSettings({
          welcomeMessage: fd.get('welcomeMessage'),
          dailyChallengeGameKey: fd.get('dailyChallengeGameKey'),
          dailyChallengeBonusXp: Number(fd.get('dailyChallengeBonusXp')),
          supportEmail: fd.get('supportEmail'),
          maintenanceMode: fd.get('maintenanceMode') === 'on'
        });
        notify('Platform settings saved.', 'success');
      } catch (err) { notify(formatFirestoreError(err), 'error'); }
    });

    // Vault admin handlers
    root.querySelectorAll('[data-vault-approve]').forEach((btn) => btn.addEventListener('click', async () => {
      const req = getState().adminVaultRequests.find((r) => r.userId === btn.dataset.vaultApprove);
      if (!req) return;
      try { await adminApproveVaultRequest(req); notify(`Approved ${req.displayName} for The Vault.`, 'success'); }
      catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));
    root.querySelectorAll('[data-vault-reject]').forEach((btn) => btn.addEventListener('click', async () => {
      const req = getState().adminVaultRequests.find((r) => r.userId === btn.dataset.vaultReject);
      if (!req) return;
      try { await adminRejectVaultRequest(req); notify(`Rejected request from ${req.displayName}.`, 'info'); }
      catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));
    root.querySelectorAll('[data-vault-revoke]').forEach((btn) => btn.addEventListener('click', async () => {
      try { await adminRevokeVaultMember(btn.dataset.vaultRevoke, btn.dataset.vaultName, 'Revoked by administrator.'); notify('Membership revoked.', 'success'); }
      catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));
    root.querySelector('#adm-vault-item-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await adminSaveVaultItem({
          title: fd.get('title'),
          description: fd.get('description'),
          category: fd.get('category'),
          durationMinutes: Number(fd.get('durationMinutes')),
          videoUrl: fd.get('videoUrl'),
          thumbnailUrl: fd.get('thumbnailUrl'),
          ageRating: fd.get('ageRating'),
          published: fd.get('published') === 'on',
          licenseConfirmed: fd.get('licenseConfirmed') === 'on'
        });
        e.target.reset();
        notify('Title added to The Vault.', 'success');
      } catch (err) { notify(formatFirestoreError(err), 'error'); }
    });
    root.querySelectorAll('[data-vault-del]').forEach((btn) => btn.addEventListener('click', async () => {
      try { await adminDeleteVaultItem(btn.dataset.vaultDel, btn.dataset.vaultTitle); notify('Removed title from The Vault.', 'success'); }
      catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));

    // Current Affairs admin handlers
    root.querySelector('#adm-ca-sync')?.addEventListener('click', async () => {
      caSyncBusy = true;
      rerender();
      try {
        const res = await adminSeedCurrentAffairsBank();
        notify(res.summary, 'success');
      } catch (err) {
        notify(formatFirestoreError(err), 'error');
      } finally {
        caSyncBusy = false;
        rerender();
      }
    });
    root.querySelectorAll('[data-ca-adm-filter]').forEach((el) => el.addEventListener('click', () => {
      caFilter = el.dataset.caAdmFilter;
      rerender();
    }));
    root.querySelector('#adm-ca-category')?.addEventListener('change', (e) => {
      caDraftCategory = e.target.value;
      const subSel = root.querySelector('#adm-ca-sub');
      if (subSel) {
        subSel.innerHTML = subCategoriesForCa(caDraftCategory)
          .map((sub) => `<option value="${esc(sub)}">${esc(sub)}</option>`)
          .join('');
      }
    });
    root.querySelector('#adm-ca-cancel-edit')?.addEventListener('click', () => {
      caEditing = null;
      rerender();
    });
    root.querySelector('#adm-ca-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await adminSaveCurrentAffairsQuestion({
          id: caEditing?.id || null,
          category: fd.get('category'),
          subCategory: fd.get('subCategory'),
          difficulty: fd.get('difficulty'),
          prompt: fd.get('prompt'),
          options: [fd.get('opt0'), fd.get('opt1'), fd.get('opt2'), fd.get('opt3')],
          correctIndex: Number(fd.get('correctIndex')),
          explanation: fd.get('explanation'),
          publicationDate: fd.get('publicationDate'),
          lastVerifiedDate: fd.get('lastVerifiedDate'),
          sourceName: fd.get('sourceName'),
          sourceUrl: fd.get('sourceUrl'),
          timeSensitive: fd.get('timeSensitive') === 'on',
          published: fd.get('published') === 'on'
        });
        notify(caEditing ? 'Question updated.' : 'Question added.', 'success');
        caEditing = null;
        e.target.reset();
        rerender();
      } catch (err) {
        notify(err?.message || formatFirestoreError(err), 'error');
      }
    });
    root.querySelectorAll('[data-ca-edit]').forEach((btn) => btn.addEventListener('click', () => {
      const target = (getState().adminCurrentAffairs || []).find((q) => q.id === btn.dataset.caEdit);
      if (!target) return;
      caEditing = target;
      caDraftCategory = target.category;
      rerender();
      root.querySelector('#adm-ca-form')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }));
    root.querySelectorAll('[data-ca-toggle-pub]').forEach((btn) => btn.addEventListener('click', async () => {
      try {
        await adminToggleCurrentAffairsPublished(btn.dataset.caTogglePub, btn.dataset.caNextPub === '1');
        notify(btn.dataset.caNextPub === '1' ? 'Question published.' : 'Question hidden from players.', 'success');
      } catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));
    root.querySelectorAll('[data-ca-del]').forEach((btn) => btn.addEventListener('click', async () => {
      try {
        await adminDeleteCurrentAffairsQuestion(btn.dataset.caDel);
        if (caEditing?.id === btn.dataset.caDel) caEditing = null;
        notify('Question deleted.', 'success');
      } catch (err) { notify(formatFirestoreError(err), 'error'); }
    }));
  }

  return {
    renderHtml,
    bindEvents,
    setTab(tab) { activeTab = tab; }
  };
}
