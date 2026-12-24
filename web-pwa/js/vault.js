// THE VAULT — Private Approved-Members Video Library (Distinct Obsidian & Champagne Gold UI)
import { esc } from './games.js';
import {
  isSafeHttpsUrl,
  submitVaultRequest,
  logVaultEvent,
  formatFirestoreError
} from './firebase-service.js';

export function createVaultController(getState, rerender, notify, openModal) {
  let selectedCategory = 'All';

  function renderHtml() {
    const s = getState();
    const hasAccess = s.isAdmin || s.vaultMember?.status === 'ACTIVE';
    const maxYear = new Date().getFullYear() - 18;
    const status = s.vaultMember?.status === 'REVOKED'
      ? 'REVOKED'
      : (s.vaultRequest?.status || 'NOT_REQUESTED');

    const badgeMap = {
      NOT_REQUESTED: ['MEMBERS ONLY', 'vault-badge-slate'],
      PENDING: ['PENDING REVIEW', 'vault-badge-gold'],
      APPROVED: ['APPROVED', 'vault-badge-emerald'],
      REJECTED: ['REJECTED', 'vault-badge-crimson'],
      REVOKED: ['ACCESS REVOKED', 'vault-badge-crimson']
    };
    const [statusLabel, statusClass] = badgeMap[status] || badgeMap.NOT_REQUESTED;

    const categories = ['All', ...new Set(s.vaultItems.map((i) => i.category).filter(Boolean))].sort((a, b) => a === 'All' ? -1 : a.localeCompare(b));
    const filtered = selectedCategory === 'All'
      ? s.vaultItems
      : s.vaultItems.filter((i) => i.category === selectedCategory);

    return `
      <div class="vault-shell">
        <div class="vault-topbar">
          <button class="vault-icon-btn" id="vault-back" aria-label="Return to Hamzyorn Play">←</button>
          <div class="vault-mark">
            <span class="vault-lock-glyph">${hasAccess ? '✦' : '🔒'}</span>
          </div>
          <div style="flex:1;min-width:0">
            <div class="vault-wordmark">THE VAULT</div>
            <div class="vault-sub">${hasAccess ? 'Private Members Library' : 'Invitation & Approval Only'}</div>
          </div>
          ${s.isAdmin ? `<button class="vault-text-btn" id="vault-manage-btn">Manage</button>` : ''}
          <button class="vault-outline-btn" id="vault-signout-btn">Sign Out</button>
        </div>

        ${!hasAccess ? `
          <div class="vault-locked-card">
            <div class="vault-lock-orb">🔒</div>
            <span class="vault-badge ${statusClass}">${esc(statusLabel)}</span>
            <h2 class="vault-heading">Private Curated Access</h2>
            <p class="vault-copy">
              The Vault is restricted to adults aged 18+ personally approved by the administrator.
              Protected catalogue records are strictly enforced by backend security rules.
            </p>
            ${s.vaultRequest?.adminNote ? `
              <div class="vault-admin-note">Administrator note: ${esc(s.vaultRequest.adminNote)}</div>
            ` : ''}
          </div>

          ${(status === 'NOT_REQUESTED' || status === 'REJECTED') ? `
            <form class="vault-form-card" id="vault-request-form">
              <div class="vault-form-title">${status === 'REJECTED' ? 'Submit Updated Request' : 'Request Membership'}</div>
              <label class="vault-label">Birth Year (${maxYear} or earlier for 18+)</label>
              <input class="vault-input" name="birthYear" type="number" min="1900" max="${maxYear}" value="${esc(s.vaultRequest?.birthYear || '')}" placeholder="e.g. 1998" required />
              <label class="vault-label">Optional message to administrator</label>
              <textarea class="vault-input" name="note" rows="2" maxlength="400" placeholder="Short note about your request"></textarea>
              <label class="vault-check-row">
                <input type="checkbox" name="adultConfirmed" required />
                <span>I confirm I am at least 18 years old and agree to follow The Vault's licensed-content rules.</span>
              </label>
              <button class="vault-gold-btn" type="submit">Request Access</button>
            </form>
          ` : ''}

          ${status === 'PENDING' ? `
            <div class="vault-pending-banner">
              ⏳ Your request is awaiting administrator approval. This library unlocks automatically once approved.
            </div>
          ` : ''}

          <button class="vault-outline-btn vault-block" id="vault-locked-exit">Sign Out of The Vault</button>
        ` : `
          <div class="vault-access-banner">
            <strong>${s.isAdmin ? 'Administrator Access' : 'Approved Member'}</strong>
            <span class="vault-sub">Authorized, licensed private video catalogue protected by Firestore Security Rules.</span>
          </div>

          ${categories.length > 1 ? `
            <div class="vault-chips">
              ${categories.map((cat) => `
                <button class="vault-chip ${selectedCategory === cat ? 'active' : ''}" data-vault-cat="${esc(cat)}">${esc(cat)}</button>
              `).join('')}
            </div>
          ` : ''}

          ${filtered.length === 0 ? `
            <div class="vault-empty">
              <div style="font-size:2rem;margin-bottom:8px">🎬</div>
              <strong>No Titles Published Yet</strong>
              <p class="vault-sub">Check back soon or add authorized titles from the Admin Console.</p>
            </div>
          ` : `
            <div class="vault-grid">
              ${filtered.map((item) => `
                <button class="vault-item-card" data-vault-open="${esc(item.id)}">
                  <div class="vault-thumb">
                    <span class="vault-play-circle">▶</span>
                  </div>
                  <div class="vault-item-body">
                    <div class="vault-badge-row">
                      <span class="vault-badge vault-badge-gold">${esc(item.category)}</span>
                      <span class="vault-badge vault-badge-slate">${esc(item.ageRating)}</span>
                    </div>
                    <div class="vault-item-title">${esc(item.title)}</div>
                    <div class="vault-item-meta">${Number(item.durationMinutes) || 1} min • ${esc(item.description)}</div>
                  </div>
                </button>
              `).join('')}
            </div>
          `}

          <button class="vault-outline-btn vault-block" id="vault-exit-btn">Sign Out of The Vault</button>
        `}
      </div>
    `;
  }

  function bindEvents(root, { onExit, onManage }) {
    const signOutVault = () => {
      const name = getState().profile?.displayName || 'Member';
      logVaultEvent(name, 'SIGNED_OUT', 'Signed out of The Vault').catch(() => {});
      notify('Signed out of The Vault.', 'info');
      onExit();
    };

    root.querySelector('#vault-back')?.addEventListener('click', onExit);
    root.querySelector('#vault-signout-btn')?.addEventListener('click', signOutVault);
    root.querySelector('#vault-locked-exit')?.addEventListener('click', signOutVault);
    root.querySelector('#vault-exit-btn')?.addEventListener('click', signOutVault);
    root.querySelector('#vault-manage-btn')?.addEventListener('click', onManage);

    root.querySelectorAll('[data-vault-cat]').forEach((btn) => {
      btn.addEventListener('click', () => {
        selectedCategory = btn.dataset.vaultCat;
        rerender();
      });
    });

    root.querySelector('#vault-request-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const s = getState();
      try {
        await submitVaultRequest({
          displayName: s.profile?.displayName || s.user?.displayName || 'Member',
          email: s.profile?.email || s.user?.email || '',
          birthYear: Number(fd.get('birthYear')),
          adultConfirmed: fd.get('adultConfirmed') === 'on',
          note: fd.get('note') || ''
        });
        notify('Access request submitted for administrator review.', 'success');
      } catch (err) {
        notify(formatFirestoreError(err), 'error');
      }
    });

    root.querySelectorAll('[data-vault-open]').forEach((card) => {
      card.addEventListener('click', () => {
        const item = getState().vaultItems.find((i) => i.id === card.dataset.vaultOpen);
        if (!item) return;
        const safeUrl = isSafeHttpsUrl(item.videoUrl) ? item.videoUrl.trim() : '';
        openModal(item.title, `
          <div class="vault-badge-row" style="margin-bottom:10px">
            <span class="vault-badge vault-badge-gold">${esc(item.category)}</span>
            <span class="vault-badge vault-badge-slate">${esc(item.ageRating)}</span>
            <span class="vault-badge vault-badge-slate">${Number(item.durationMinutes) || 1} min</span>
          </div>
          <p style="margin-bottom:12px">${esc(item.description)}</p>
          <p class="muted small" style="margin-bottom:14px">Licensed content verified by administrator. Opens securely in your authorized HTTPS video host.</p>
          ${safeUrl
            ? `<a class="vault-gold-btn" style="display:flex;justify-content:center;text-decoration:none" href="${esc(safeUrl)}" target="_blank" rel="noopener noreferrer" id="vault-watch-link">▶ Watch Securely</a>`
            : `<p class="muted">Invalid video link blocked for security.</p>`
          }
        `, (mRoot, close) => {
          mRoot.querySelector('#vault-watch-link')?.addEventListener('click', () => {
            const name = getState().profile?.displayName || 'Member';
            logVaultEvent(name, 'VIEWED', `Opened Vault title: ${String(item.title).slice(0, 80)}`).catch(() => {});
            setTimeout(close, 150);
          });
        });
      });
    });
  }

  return { renderHtml, bindEvents };
}
