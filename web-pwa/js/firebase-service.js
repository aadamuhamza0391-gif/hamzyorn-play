// Firebase Web SDK v11.0.2 (ES Modules via official gstatic CDN)
// Connects to the exact same Firestore database and enforces the exact same firestore.rules
// as the Hamzyorn Play Android app.

import { initializeApp } from 'https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js';
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  reauthenticateWithPopup,
  signOut,
  onAuthStateChanged
} from 'https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js';
import {
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  query,
  orderBy,
  limit,
  where,
  onSnapshot,
  serverTimestamp,
  writeBatch
} from 'https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js';

import { APP_CONFIG, FIREBASE_CONFIG, FIRESTORE_DATABASE_ID, GAME_KEYS, calculateLevelFromXp } from './config.js';
import {
  BADGE_DEFINITIONS,
  STARTER_GAMES,
  STARTER_LESSONS,
  STARTER_QUESTIONS,
  STARTER_COMPETITIONS,
  STARTER_ANNOUNCEMENTS
} from './starter-content.js';
import { CA_CONSTANTS, CA_STARTER_BANK, isIsoDate } from './current-affairs-bank.js';

const app = initializeApp(FIREBASE_CONFIG);
export const auth = getAuth(app);

// Offline-resilient Firestore targeting the exact named database
export const db = initializeFirestore(
  app,
  {
    localCache: persistentLocalCache({
      tabManager: persistentMultipleTabManager()
    })
  },
  FIRESTORE_DATABASE_ID
);

const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: 'select_account' });

let activityTrackingConsent = true;

function hashCode(str) {
  let hash = 0;
  for (let i = 0; i < str.length; i += 1) {
    hash = ((hash << 5) - hash) + str.charCodeAt(i);
    hash |= 0;
  }
  return Math.abs(hash);
}

function generateUniqueCode(uid) {
  return `HP-${(hashCode(uid) % 900000) + 100000}`;
}

function sanitizeUsername(raw, uid) {
  const cleaned = (raw || '')
    .toLowerCase()
    .replace(/[^a-z0-9_]+/g, '_')
    .replace(/^_+|_+$/g, '')
    .slice(0, 24);
  return cleaned.length >= 2 ? cleaned : `player_${uid.slice(0, 5).toLowerCase()}`;
}

function sanitizeDocId(raw) {
  return (raw || '').replace(/[^a-zA-Z0-9_-]/g, '_').slice(0, 120) || `doc_${Date.now()}`;
}

function requireUid() {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Please sign in with Google first.');
  return uid;
}

export function isVerifiedAdmin() {
  const user = auth.currentUser;
  if (!user) return false;
  return Boolean(
    user.emailVerified &&
    (user.email || '').toLowerCase() === APP_CONFIG.adminEmail.toLowerCase()
  );
}

export async function hasAdminRoleInDatabase() {
  if (isVerifiedAdmin()) return true;
  const uid = auth.currentUser?.uid;
  if (!uid) return false;
  try {
    const snap = await getDoc(doc(db, 'admins', uid));
    return snap.exists();
  } catch {
    return false;
  }
}

export function formatAuthError(error) {
  const code = error?.code || '';
  if (code === 'auth/unauthorized-domain') {
    return `Domain "${window.location.hostname}" is not yet authorized in Firebase Authentication. Add it under Firebase Console → Authentication → Settings → Authorized domains.`;
  }
  if (code === 'auth/disallowed-useragent') {
    return 'Google Sign-In is blocked inside in-app browsers. Please open this link in Chrome or your default browser.';
  }
  if (code === 'auth/popup-blocked') {
    return 'Popup blocked by your browser. Please allow popups for this site or try again in Chrome.';
  }
  if (code === 'auth/popup-closed-by-user') {
    return 'Sign-in popup was closed before completing.';
  }
  if (code === 'auth/network-request-failed') {
    return 'Network unavailable. Check your internet connection and try again.';
  }
  return error?.message || 'Unable to sign in right now. Please try again.';
}

export function formatFirestoreError(error) {
  const code = error?.code || '';
  if (code === 'permission-denied') {
    return 'Access denied by cloud security rules. Make sure you are signed in with the authorized account.';
  }
  if (code === 'unavailable') {
    return 'You appear to be offline or the cloud database is temporarily unreachable. Please retry when connected.';
  }
  return error?.message || 'Cloud database request failed.';
}

// --- AUTH ---
export function subscribeAuth(callback) {
  return onAuthStateChanged(auth, callback);
}

export async function checkRedirectSignIn() {
  try {
    await getRedirectResult(auth);
  } catch (err) {
    return formatAuthError(err);
  }
  return null;
}

export async function signInWithGoogle() {
  try {
    await signInWithPopup(auth, googleProvider);
  } catch (err) {
    if (err?.code === 'auth/popup-blocked' || err?.code === 'auth/operation-not-supported-in-this-environment') {
      await signInWithRedirect(auth, googleProvider);
      return;
    }
    throw err;
  }
}

export async function signOutUser() {
  await signOut(auth);
}

export async function ensureUserProfileExists() {
  const user = auth.currentUser;
  if (!user) throw new Error('Not authenticated');
  const uid = user.uid;
  const userRef = doc(db, 'users', uid);
  const lbRef = doc(db, 'leaderboard', uid);

  const snap = await getDoc(userRef);
  if (snap.exists()) {
    const existing = { id: snap.id, ...snap.data() };
    activityTrackingConsent = existing.privacyAccepted !== false;

    const lbSnap = await getDoc(lbRef);
    if (!lbSnap.exists()) {
      await setDoc(lbRef, {
        userId: uid,
        username: (existing.username || sanitizeUsername(existing.displayName, uid)).slice(0, 32),
        displayName: (existing.displayName || user.displayName || 'Player').slice(0, 60),
        photoUrl: (existing.photoUrl || user.photoURL || '').slice(0, 500),
        xp: Math.max(0, Math.round(existing.xp || 0)),
        level: Math.max(1, Math.round(existing.level || 1)),
        totalPoints: Math.max(0, Math.round(existing.totalPoints || 0)),
        dailyPoints: Math.max(0, Math.round(existing.dailyPoints || 0)),
        weeklyPoints: Math.max(0, Math.round(existing.weeklyPoints || 0)),
        gamesPlayed: Math.max(0, Math.round(existing.gamesPlayed || 0)),
        updatedAt: serverTimestamp()
      });
    }

    if (existing.privacyAccepted !== false) {
      await logActivityInternal(uid, existing.username || 'player', 'SIGN_IN', 'Signed in to Hamzyorn Play Web');
    }
    return existing;
  }

  const displayName = (user.displayName || (user.email || 'Player').split('@')[0]).slice(0, 60);
  const username = sanitizeUsername(displayName, uid);
  const uniqueCode = generateUniqueCode(uid);
  const photoUrl = (user.photoURL || '').slice(0, 500);

  const payload = {
    userId: uid,
    uniqueCode,
    username,
    displayName,
    email: (user.email || '').slice(0, 120),
    photoUrl,
    role: 'USER',
    status: 'ACTIVE',
    xp: 0,
    level: 1,
    totalPoints: 0,
    dailyPoints: 0,
    weeklyPoints: 0,
    gamesPlayed: 0,
    lessonsCompleted: 0,
    streakDays: 1,
    soundEnabled: true,
    privacyAccepted: true,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };

  await setDoc(userRef, payload);
  await setDoc(lbRef, {
    userId: uid,
    username,
    displayName,
    photoUrl,
    xp: 0,
    level: 1,
    totalPoints: 0,
    dailyPoints: 0,
    weeklyPoints: 0,
    gamesPlayed: 0,
    updatedAt: serverTimestamp()
  });

  await logActivityInternal(uid, username, 'SIGN_UP', 'Joined Hamzyorn Play Web');
  const createdSnap = await getDoc(userRef);
  return createdSnap.exists() ? { id: createdSnap.id, ...createdSnap.data() } : { id: uid, ...payload };
}

// --- REALTIME LISTENERS ---
function snapList(colQuery, cb, onErr) {
  return onSnapshot(
    colQuery,
    (snapshot) => {
      cb(snapshot.docs.map((d) => ({ id: d.id, ...d.data() })));
    },
    (err) => {
      if (onErr) onErr(err);
    }
  );
}

export function observeUserProfile(uid, cb, onErr) {
  return onSnapshot(
    doc(db, 'users', uid),
    (snap) => {
      if (!snap.exists()) {
        cb(null);
        return;
      }
      const data = { id: snap.id, ...snap.data() };
      activityTrackingConsent = data.privacyAccepted !== false;
      cb(data);
    },
    onErr
  );
}

export const observeLeaderboard = (cb, onErr) =>
  snapList(query(collection(db, 'leaderboard'), orderBy('totalPoints', 'desc'), limit(50)), cb, onErr);

export const observeUserScores = (uid, cb, onErr) =>
  snapList(query(collection(db, 'users', uid, 'scores'), orderBy('createdAt', 'desc'), limit(40)), cb, onErr);

export const observeUserProgress = (uid, cb, onErr) =>
  snapList(collection(db, 'users', uid, 'progress'), cb, onErr);

export const observeUserAchievements = (uid, cb, onErr) =>
  snapList(collection(db, 'users', uid, 'achievements'), cb, onErr);

export const observeGamesCatalog = (cb, onErr) =>
  snapList(collection(db, 'games'), cb, onErr);

export const observeLessons = (cb, onErr) =>
  snapList(collection(db, 'lessons'), cb, onErr);

export const observeQuizQuestions = (cb, onErr) =>
  snapList(collection(db, 'quiz_questions'), cb, onErr);

export const observeCompetitions = (cb, onErr) =>
  snapList(collection(db, 'competitions'), cb, onErr);

export const observeAnnouncements = (cb, onErr) =>
  snapList(query(collection(db, 'announcements'), orderBy('createdAt', 'desc'), limit(30)), cb, onErr);

export function observePlatformSettings(cb, onErr) {
  return onSnapshot(
    doc(db, 'settings', 'platform'),
    (snap) => cb(snap.exists() ? { id: snap.id, ...snap.data() } : null),
    onErr
  );
}

// Admin realtime listeners
export const observeAllUsersAdmin = (cb, onErr) =>
  snapList(collection(db, 'users'), cb, onErr);

export const observeAllFeedbackAdmin = (cb, onErr) =>
  snapList(query(collection(db, 'feedback'), orderBy('createdAt', 'desc')), cb, onErr);

export const observeActivityLogsAdmin = (cb, onErr) =>
  snapList(query(collection(db, 'activity_logs'), orderBy('createdAt', 'desc'), limit(50)), cb, onErr);

// --- USER MUTATIONS ---
async function logActivityInternal(uid, username, eventType, detail) {
  if (!activityTrackingConsent && eventType !== 'ADMIN_SYNC' && eventType !== 'SIGN_UP') return;
  try {
    await setDoc(doc(collection(db, 'activity_logs')), {
      userId: uid,
      username: (username || 'player').slice(0, 60),
      eventType: (eventType || 'EVENT').slice(0, 40),
      detail: (detail || eventType).slice(0, 240),
      createdAt: serverTimestamp()
    });
  } catch (err) {
    console.warn('Activity log skipped:', err?.code || err?.message);
  }
}

export async function updateProfileDetails(username, displayName, soundEnabled) {
  const uid = requireUid();
  const cleanUser = (username || '').trim().slice(0, 32);
  const cleanDisplay = (displayName || '').trim().slice(0, 60);
  if (cleanUser.length < 2) throw new Error('Username must be at least 2 characters.');
  if (!cleanDisplay) throw new Error('Display name cannot be empty.');

  await updateDoc(doc(db, 'users', uid), {
    username: cleanUser,
    displayName: cleanDisplay,
    soundEnabled: Boolean(soundEnabled),
    updatedAt: serverTimestamp()
  });

  await updateDoc(doc(db, 'leaderboard', uid), {
    username: cleanUser,
    displayName: cleanDisplay,
    updatedAt: serverTimestamp()
  });
}

export async function updatePrivacyConsent(accepted) {
  const uid = requireUid();
  await updateDoc(doc(db, 'users', uid), {
    privacyAccepted: Boolean(accepted),
    updatedAt: serverTimestamp()
  });
  activityTrackingConsent = Boolean(accepted);
}

export async function recordGameCompletion(profile, result, existingBadgeKeys) {
  const uid = requireUid();
  const score = Math.max(0, Math.round(result.score));
  const pointsEarned = Math.max(0, Math.round(result.pointsEarned));
  const xpEarned = Math.max(0, Math.round(result.xpEarned));
  const durationSeconds = Math.max(1, Math.round(result.durationSeconds));

  await setDoc(doc(collection(db, 'users', uid, 'scores')), {
    userId: uid,
    gameKey: result.gameKey.slice(0, 64),
    gameTitle: result.gameTitle.slice(0, 80),
    difficulty: result.difficulty,
    score,
    pointsEarned,
    xpEarned,
    durationSeconds,
    createdAt: serverTimestamp()
  });

  const newGamesPlayed = Math.round(profile.gamesPlayed || 0) + 1;
  const provisionalXp = Math.round(profile.xp || 0) + xpEarned;
  const provisionalLevel = calculateLevelFromXp(provisionalXp);

  const newlyUnlocked = BADGE_DEFINITIONS.filter((badge) => {
    if (existingBadgeKeys.has(badge.key)) return false;
    switch (badge.key) {
      case 'first_victory': return true;
      case 'math_whiz': return result.gameKey === GAME_KEYS.MATH && score >= 100;
      case 'quiz_master': return [GAME_KEYS.GENERAL_KNOWLEDGE, GAME_KEYS.SCIENCE, GAME_KEYS.GEOGRAPHY, GAME_KEYS.VOCABULARY].includes(result.gameKey) && score >= 100;
      case 'word_smith': return result.gameKey === GAME_KEYS.WORD_GUESS && score >= 60;
      case 'memory_pro': return result.gameKey === GAME_KEYS.MEMORY_MATCH && score >= 60;
      case 'puzzle_solver': return result.gameKey === GAME_KEYS.NUMBER_PUZZLE && score >= 80;
      case 'speed_demon': return result.gameKey === GAME_KEYS.REACTION_SPEED && score >= 140;
      case 'current_affairs_rookie': return result.gameKey === GAME_KEYS.CURRENT_AFFAIRS;
      case 'nigeria_scholar': return result.gameKey === GAME_KEYS.CURRENT_AFFAIRS && score >= 100;
      case 'world_observer': return result.gameKey === GAME_KEYS.CURRENT_AFFAIRS && score >= 180;
      case 'level_3': return provisionalLevel >= 3;
      case 'streak_5': return newGamesPlayed >= 5;
      default: return false;
    }
  });

  let badgeXpBonus = 0;
  for (const badge of newlyUnlocked) {
    badgeXpBonus += badge.xpReward;
    await setDoc(doc(db, 'users', uid, 'achievements', badge.key), {
      userId: uid,
      badgeKey: badge.key,
      title: badge.title,
      description: badge.description,
      xpReward: badge.xpReward,
      unlockedAt: serverTimestamp()
    });
  }

  const finalXp = Math.round(profile.xp || 0) + xpEarned + badgeXpBonus;
  const finalLevel = calculateLevelFromXp(finalXp);
  const finalTotalPoints = Math.round(profile.totalPoints || 0) + pointsEarned;
  const finalDaily = Math.round(profile.dailyPoints || 0) + pointsEarned;
  const finalWeekly = Math.round(profile.weeklyPoints || 0) + pointsEarned;

  await updateDoc(doc(db, 'users', uid), {
    xp: finalXp,
    level: finalLevel,
    totalPoints: finalTotalPoints,
    dailyPoints: finalDaily,
    weeklyPoints: finalWeekly,
    gamesPlayed: newGamesPlayed,
    updatedAt: serverTimestamp()
  });

  await setDoc(doc(db, 'leaderboard', uid), {
    userId: uid,
    username: (profile.username || 'player').slice(0, 32),
    displayName: (profile.displayName || 'Player').slice(0, 60),
    photoUrl: (profile.photoUrl || '').slice(0, 500),
    xp: finalXp,
    level: finalLevel,
    totalPoints: finalTotalPoints,
    dailyPoints: finalDaily,
    weeklyPoints: finalWeekly,
    gamesPlayed: newGamesPlayed,
    updatedAt: serverTimestamp()
  });

  await logActivityInternal(uid, profile.username || 'player', 'GAME_PLAYED', `${result.gameTitle} (${score} pts)`);
  return newlyUnlocked;
}

export async function recordLessonCompletion(profile, lesson, quizScorePercent, alreadyCompleted, existingBadgeKeys) {
  const uid = requireUid();
  const safeId = sanitizeDocId(lesson.id);
  const progressRef = doc(db, 'users', uid, 'progress', safeId);
  const snap = await getDoc(progressRef);
  const clampedScore = Math.max(0, Math.min(100, Math.round(quizScorePercent)));

  if (snap.exists()) {
    const prevBest = Math.round(snap.data().bestQuizScore || 0);
    await updateDoc(progressRef, {
      completed: true,
      bestQuizScore: Math.max(prevBest, clampedScore),
      updatedAt: serverTimestamp()
    });
  } else {
    await setDoc(progressRef, {
      userId: uid,
      lessonId: safeId,
      subject: lesson.subject.slice(0, 64),
      completed: true,
      bestQuizScore: clampedScore,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }

  if (!alreadyCompleted) {
    const newLessons = Math.round(profile.lessonsCompleted || 0) + 1;
    let extraXp = Math.round(lesson.xpReward || 50);
    const unlocked = [];
    if (newLessons >= 3 && !existingBadgeKeys.has('scholar')) {
      const badge = BADGE_DEFINITIONS.find((b) => b.key === 'scholar');
      if (badge) {
        extraXp += badge.xpReward;
        unlocked.push(badge);
        await setDoc(doc(db, 'users', uid, 'achievements', badge.key), {
          userId: uid,
          badgeKey: badge.key,
          title: badge.title,
          description: badge.description,
          xpReward: badge.xpReward,
          unlockedAt: serverTimestamp()
        });
      }
    }

    const newXp = Math.round(profile.xp || 0) + extraXp;
    const newLevel = calculateLevelFromXp(newXp);
    const bonusPoints = extraXp * 2;
    const finalTotal = Math.round(profile.totalPoints || 0) + bonusPoints;
    const finalDaily = Math.round(profile.dailyPoints || 0) + bonusPoints;
    const finalWeekly = Math.round(profile.weeklyPoints || 0) + bonusPoints;

    await updateDoc(doc(db, 'users', uid), {
      xp: newXp,
      level: newLevel,
      totalPoints: finalTotal,
      dailyPoints: finalDaily,
      weeklyPoints: finalWeekly,
      lessonsCompleted: newLessons,
      updatedAt: serverTimestamp()
    });

    await setDoc(doc(db, 'leaderboard', uid), {
      userId: uid,
      username: (profile.username || 'player').slice(0, 32),
      displayName: (profile.displayName || 'Player').slice(0, 60),
      photoUrl: (profile.photoUrl || '').slice(0, 500),
      xp: newXp,
      level: newLevel,
      totalPoints: finalTotal,
      dailyPoints: finalDaily,
      weeklyPoints: finalWeekly,
      gamesPlayed: Math.round(profile.gamesPlayed || 0),
      updatedAt: serverTimestamp()
    });

    await logActivityInternal(uid, profile.username || 'player', 'LESSON_DONE', lesson.title.slice(0, 120));
    return unlocked;
  }
  return [];
}

export async function submitFeedback(username, category, message) {
  const uid = requireUid();
  const trimmed = (message || '').trim().slice(0, 1500);
  if (trimmed.length < 4) throw new Error('Message must be at least 4 characters.');
  await setDoc(doc(collection(db, 'feedback')), {
    userId: uid,
    username: (username || 'player').slice(0, 60),
    category: (category || 'FEEDBACK').toUpperCase(),
    message: trimmed,
    status: 'OPEN',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
  await logActivityInternal(uid, username || 'player', 'FEEDBACK', `Submitted ${category} report`);
}

export async function deleteCurrentUserAccount() {
  const user = auth.currentUser;
  if (!user) throw new Error('You must be signed in to delete your account.');
  const uid = user.uid;

  try {
    const [scoresSnap, progressSnap, achievementsSnap, feedbackSnap, logsSnap] = await Promise.all([
      getDocs(collection(db, 'users', uid, 'scores')),
      getDocs(collection(db, 'users', uid, 'progress')),
      getDocs(collection(db, 'users', uid, 'achievements')),
      getDocs(query(collection(db, 'feedback'), where('userId', '==', uid))),
      getDocs(query(collection(db, 'activity_logs'), where('userId', '==', uid)))
    ]);

    const refs = [
      ...scoresSnap.docs.map((d) => d.ref),
      ...progressSnap.docs.map((d) => d.ref),
      ...achievementsSnap.docs.map((d) => d.ref),
      ...feedbackSnap.docs.map((d) => d.ref),
      ...logsSnap.docs.map((d) => d.ref),
      doc(db, 'leaderboard', uid),
      doc(db, 'users', uid)
    ];

    for (let i = 0; i < refs.length; i += 400) {
      const batch = writeBatch(db);
      refs.slice(i, i + 400).forEach((ref) => batch.delete(ref));
      await batch.commit();
    }

    await user.delete();
  } catch (err) {
    if (err?.code === 'auth/requires-recent-login') {
      await reauthenticateWithPopup(user, googleProvider);
      await user.delete();
      return;
    }
    throw err;
  }
}

// --- ADMIN MUTATIONS ---
export async function adminSetUserStatus(targetUid, newStatus) {
  await updateDoc(doc(db, 'users', targetUid), {
    status: newStatus,
    updatedAt: serverTimestamp()
  });
}

export async function adminSaveGame(game) {
  const id = sanitizeDocId(game.id || game.gameKey);
  const ref = doc(db, 'games', id);
  const snap = await getDoc(ref);
  const payload = {
    gameKey: game.gameKey.trim().slice(0, 64),
    title: game.title.trim().slice(0, 80),
    subtitle: game.subtitle.trim().slice(0, 160),
    category: game.category.trim().slice(0, 40),
    instructions: game.instructions.trim().slice(0, 1000),
    featured: Boolean(game.featured),
    active: Boolean(game.active),
    hasTimer: Boolean(game.hasTimer),
    orderIndex: Math.max(0, Math.min(1000, Math.round(Number(game.orderIndex) || 1))),
    updatedAt: serverTimestamp()
  };
  if (snap.exists()) await updateDoc(ref, payload);
  else await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
}

export const adminDeleteGame = (id) => deleteDoc(doc(db, 'games', id));

export async function adminSaveLesson(lesson) {
  const ref = lesson.id ? doc(db, 'lessons', sanitizeDocId(lesson.id)) : doc(collection(db, 'lessons'));
  const snap = lesson.id ? await getDoc(ref) : null;
  const payload = {
    subject: lesson.subject.trim().slice(0, 64),
    title: lesson.title.trim().slice(0, 120),
    summary: lesson.summary.trim().slice(0, 300),
    content: lesson.content.trim().slice(0, 10000),
    practicePrompt: lesson.practicePrompt.trim().slice(0, 500),
    practiceAnswer: lesson.practiceAnswer.trim().slice(0, 300),
    explanation: lesson.explanation.trim().slice(0, 1000),
    difficulty: (lesson.difficulty || 'BEGINNER').toUpperCase(),
    durationMinutes: Math.max(1, Math.min(180, Math.round(Number(lesson.durationMinutes) || 5))),
    xpReward: Math.max(0, Math.min(5000, Math.round(Number(lesson.xpReward) || 50))),
    published: Boolean(lesson.published),
    orderIndex: Math.max(0, Math.min(1000, Math.round(Number(lesson.orderIndex) || 1))),
    updatedAt: serverTimestamp()
  };
  if (snap?.exists()) await updateDoc(ref, payload);
  else await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
}

export const adminDeleteLesson = (id) => deleteDoc(doc(db, 'lessons', id));

export async function adminSaveQuizQuestion(q) {
  const ref = q.id ? doc(db, 'quiz_questions', sanitizeDocId(q.id)) : doc(collection(db, 'quiz_questions'));
  const snap = q.id ? await getDoc(ref) : null;
  const options = q.options.map((o) => o.trim()).filter(Boolean).slice(0, 6);
  const payload = {
    subject: q.subject.trim().slice(0, 64),
    category: q.category.trim().slice(0, 64),
    prompt: q.prompt.trim().slice(0, 500),
    options,
    correctIndex: Math.max(0, Math.min(options.length - 1, Math.round(Number(q.correctIndex) || 0))),
    explanation: q.explanation.trim().slice(0, 600),
    difficulty: (q.difficulty || 'EASY').toUpperCase(),
    updatedAt: serverTimestamp()
  };
  if (snap?.exists()) await updateDoc(ref, payload);
  else await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
}

export const adminDeleteQuizQuestion = (id) => deleteDoc(doc(db, 'quiz_questions', id));

export async function adminSaveCompetition(comp) {
  const ref = comp.id ? doc(db, 'competitions', sanitizeDocId(comp.id)) : doc(collection(db, 'competitions'));
  const snap = comp.id ? await getDoc(ref) : null;
  const payload = {
    title: comp.title.trim().slice(0, 100),
    description: comp.description.trim().slice(0, 500),
    gameKey: comp.gameKey.trim().slice(0, 64),
    targetScore: Math.max(1, Math.min(1000000, Math.round(Number(comp.targetScore) || 100))),
    xpReward: Math.max(0, Math.min(10000, Math.round(Number(comp.xpReward) || 150))),
    period: (comp.period || 'WEEKLY').toUpperCase(),
    active: Boolean(comp.active),
    updatedAt: serverTimestamp()
  };
  if (snap?.exists()) await updateDoc(ref, payload);
  else await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
}

export const adminDeleteCompetition = (id) => deleteDoc(doc(db, 'competitions', id));

export async function adminSaveAnnouncement(ann) {
  const ref = ann.id ? doc(db, 'announcements', sanitizeDocId(ann.id)) : doc(collection(db, 'announcements'));
  const snap = ann.id ? await getDoc(ref) : null;
  const payload = {
    title: ann.title.trim().slice(0, 120),
    message: ann.message.trim().slice(0, 1500),
    category: (ann.category || 'NEWS').toUpperCase(),
    pinned: Boolean(ann.pinned),
    authorName: APP_CONFIG.developer,
    updatedAt: serverTimestamp()
  };
  if (snap?.exists()) await updateDoc(ref, payload);
  else await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
}

export const adminDeleteAnnouncement = (id) => deleteDoc(doc(db, 'announcements', id));

export const adminUpdateFeedbackStatus = (id, status) =>
  updateDoc(doc(db, 'feedback', id), { status: status.toUpperCase(), updatedAt: serverTimestamp() });

export const adminSaveSettings = (settings) =>
  setDoc(doc(db, 'settings', 'platform'), {
    welcomeMessage: settings.welcomeMessage.trim().slice(0, 240),
    dailyChallengeGameKey: settings.dailyChallengeGameKey.trim().slice(0, 64),
    dailyChallengeBonusXp: Math.max(0, Math.min(5000, Math.round(Number(settings.dailyChallengeBonusXp) || 120))),
    maintenanceMode: Boolean(settings.maintenanceMode),
    supportEmail: settings.supportEmail.trim().slice(0, 120),
    updatedAt: serverTimestamp()
  });

export async function adminSeedStarterContent() {
  const uid = requireUid();
  if (!(await hasAdminRoleInDatabase())) {
    throw new Error('Administrator authorization required to sync the starter catalog.');
  }

  const [gamesSnap, lessonsSnap, questionsSnap, compsSnap, annsSnap, settingsSnap] = await Promise.all([
    getDocs(collection(db, 'games')),
    getDocs(collection(db, 'lessons')),
    getDocs(collection(db, 'quiz_questions')),
    getDocs(collection(db, 'competitions')),
    getDocs(collection(db, 'announcements')),
    getDoc(doc(db, 'settings', 'platform'))
  ]);

  const gameIds = new Set(gamesSnap.docs.map((d) => d.id));
  const gameKeys = new Set(gamesSnap.docs.map((d) => (d.data().gameKey || '').trim().toLowerCase()));
  const lessonIds = new Set(lessonsSnap.docs.map((d) => d.id));
  const lessonKeys = new Set(lessonsSnap.docs.map((d) => `${(d.data().subject || '').trim().toLowerCase()}|${(d.data().title || '').trim().toLowerCase()}`));
  const qIds = new Set(questionsSnap.docs.map((d) => d.id));
  const qPrompts = new Set(questionsSnap.docs.map((d) => (d.data().prompt || '').trim().toLowerCase()));
  const compIds = new Set(compsSnap.docs.map((d) => d.id));
  const compTitles = new Set(compsSnap.docs.map((d) => (d.data().title || '').trim().toLowerCase()));
  const annIds = new Set(annsSnap.docs.map((d) => d.id));
  const annTitles = new Set(annsSnap.docs.map((d) => (d.data().title || '').trim().toLowerCase()));

  const writes = [];
  let gamesAdded = 0;
  let lessonsAdded = 0;
  let questionsAdded = 0;
  let compsAdded = 0;
  let annsAdded = 0;
  let settingsInit = false;
  let skipped = 0;

  for (const g of STARTER_GAMES) {
    const id = sanitizeDocId(g.id || g.gameKey);
    if (gameIds.has(id) || gameKeys.has(g.gameKey.toLowerCase())) { skipped += 1; continue; }
    writes.push([doc(db, 'games', id), {
      gameKey: g.gameKey, title: g.title, subtitle: g.subtitle, category: g.category,
      instructions: g.instructions, featured: g.featured, active: g.active,
      hasTimer: g.hasTimer, orderIndex: g.orderIndex,
      createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    }]);
    gamesAdded += 1;
  }

  for (const l of STARTER_LESSONS) {
    const id = sanitizeDocId(l.id);
    const natKey = `${l.subject.toLowerCase()}|${l.title.toLowerCase()}`;
    if (lessonIds.has(id) || lessonKeys.has(natKey)) { skipped += 1; continue; }
    writes.push([doc(db, 'lessons', id), {
      subject: l.subject, title: l.title, summary: l.summary, content: l.content,
      practicePrompt: l.practicePrompt, practiceAnswer: l.practiceAnswer,
      explanation: l.explanation, difficulty: l.difficulty, durationMinutes: l.durationMinutes,
      xpReward: l.xpReward, published: l.published, orderIndex: l.orderIndex,
      createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    }]);
    lessonsAdded += 1;
  }

  for (const q of STARTER_QUESTIONS) {
    const id = sanitizeDocId(q.id);
    if (qIds.has(id) || qPrompts.has(q.prompt.toLowerCase())) { skipped += 1; continue; }
    writes.push([doc(db, 'quiz_questions', id), {
      subject: q.subject, category: q.category, prompt: q.prompt, options: q.options,
      correctIndex: q.correctIndex, explanation: q.explanation, difficulty: q.difficulty,
      createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    }]);
    questionsAdded += 1;
  }

  for (const c of STARTER_COMPETITIONS) {
    const id = sanitizeDocId(c.id);
    if (compIds.has(id) || compTitles.has(c.title.toLowerCase())) { skipped += 1; continue; }
    writes.push([doc(db, 'competitions', id), {
      title: c.title, description: c.description, gameKey: c.gameKey,
      targetScore: c.targetScore, xpReward: c.xpReward, period: c.period, active: c.active,
      createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    }]);
    compsAdded += 1;
  }

  for (const a of STARTER_ANNOUNCEMENTS) {
    const id = sanitizeDocId(a.id);
    if (annIds.has(id) || annTitles.has(a.title.toLowerCase())) { skipped += 1; continue; }
    writes.push([doc(db, 'announcements', id), {
      title: a.title, message: a.message, category: a.category, pinned: a.pinned,
      authorName: a.authorName, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    }]);
    annsAdded += 1;
  }

  if (!settingsSnap.exists()) {
    writes.push([doc(db, 'settings', 'platform'), {
      welcomeMessage: 'Play. Learn. Compete. Master every challenge.',
      dailyChallengeGameKey: GAME_KEYS.MATH,
      dailyChallengeBonusXp: 120,
      maintenanceMode: false,
      supportEmail: APP_CONFIG.supportEmail,
      updatedAt: serverTimestamp()
    }]);
    settingsInit = true;
  } else {
    skipped += 1;
  }

  for (let i = 0; i < writes.length; i += 400) {
    const batch = writeBatch(db);
    writes.slice(i, i + 400).forEach(([ref, payload]) => batch.set(ref, payload));
    await batch.commit();
  }

  const totalAdded = gamesAdded + lessonsAdded + questionsAdded + compsAdded + annsAdded + (settingsInit ? 1 : 0);
  if (totalAdded > 0) {
    await logActivityInternal(uid, auth.currentUser?.displayName || 'admin', 'ADMIN_SYNC', `Synced ${totalAdded} starter records`);
  }
  return {
    totalAdded,
    skipped,
    summary: totalAdded === 0
      ? `Cloud catalog is already up to date — ${skipped} existing records preserved (no duplicates created).`
      : `Synced ${totalAdded} new records (${gamesAdded} games, ${lessonsAdded} lessons, ${questionsAdded} quizzes, ${compsAdded} challenges, ${annsAdded} broadcasts${settingsInit ? ', 1 settings' : ''}) • ${skipped} existing preserved.`
  };
}

// =========================================================================
// --- THE VAULT (Private Approved-Members Section) ---
// =========================================================================

export function isSafeHttpsUrl(raw) {
  const trimmed = String(raw || '').trim();
  return trimmed.length >= 8 && trimmed.length <= 500 && /^https:\/\/\S+$/i.test(trimmed);
}

export function observeMyVaultRequest(uid, onData, onError) {
  return onSnapshot(doc(db, 'vault_requests', uid), (snap) => {
    onData(snap.exists() ? { id: snap.id, ...snap.data() } : null);
  }, onError);
}

export function observeMyVaultMember(uid, onData, onError) {
  return onSnapshot(doc(db, 'vault_members', uid), (snap) => {
    onData(snap.exists() ? { id: snap.id, ...snap.data() } : null);
  }, onError);
}

// IMPORTANT: Always include where('published', '==', true) so Firestore rules allow list for approved members.
export function observePublishedVaultItems(onData, onError) {
  const q = query(collection(db, 'vault_items'), where('published', '==', true));
  return onSnapshot(q, (snap) => {
    const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    rows.sort((a, b) => (b.updatedAt?.seconds || 0) - (a.updatedAt?.seconds || 0));
    onData(rows);
  }, onError);
}

export function observeAllVaultRequestsAdmin(onData, onError) {
  return onSnapshot(collection(db, 'vault_requests'), (snap) => {
    const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    rows.sort((a, b) => (b.updatedAt?.seconds || 0) - (a.updatedAt?.seconds || 0));
    onData(rows);
  }, onError);
}

export function observeAllVaultMembersAdmin(onData, onError) {
  return onSnapshot(collection(db, 'vault_members'), (snap) => {
    const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    rows.sort((a, b) => (b.updatedAt?.seconds || 0) - (a.updatedAt?.seconds || 0));
    onData(rows);
  }, onError);
}

export function observeAllVaultItemsAdmin(onData, onError) {
  return onSnapshot(collection(db, 'vault_items'), (snap) => {
    const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    rows.sort((a, b) => (b.updatedAt?.seconds || 0) - (a.updatedAt?.seconds || 0));
    onData(rows);
  }, onError);
}

export function observeVaultLogsAdmin(onData, onError) {
  return onSnapshot(collection(db, 'vault_logs'), (snap) => {
    const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    rows.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
    onData(rows.slice(0, 80));
  }, onError);
}

export async function logVaultEvent(username, eventType, detail) {
  const uid = requireUid();
  await setDoc(doc(collection(db, 'vault_logs')), {
    userId: uid,
    username: String(username || 'Member').trim().slice(0, 80) || 'Member',
    eventType,
    detail: String(detail || eventType).trim().slice(0, 240) || eventType,
    createdAt: serverTimestamp()
  });
}

export async function submitVaultRequest({ displayName, email, birthYear, adultConfirmed, note }) {
  const uid = requireUid();
  const maxBirthYear = new Date().getFullYear() - 18;
  const year = Math.round(Number(birthYear));
  if (!adultConfirmed) throw new Error('You must confirm that you are 18 or older.');
  if (!Number.isInteger(year) || year < 1900 || year > maxBirthYear) {
    throw new Error(`Access is restricted to adults aged 18+ (birth year ${maxBirthYear} or earlier).`);
  }

  const cleanName = String(displayName || auth.currentUser?.displayName || 'Member').trim().slice(0, 80) || 'Member';
  const cleanEmail = String(email || auth.currentUser?.email || '').trim().slice(0, 120);
  const cleanNote = String(note || '').trim().slice(0, 400);
  const ref = doc(db, 'vault_requests', uid);
  const existing = await getDoc(ref);

  if (existing.exists()) {
    const status = existing.data().status || 'PENDING';
    if (status === 'PENDING') throw new Error('Your access request is already pending review.');
    if (status === 'APPROVED') throw new Error('Your membership is already approved.');
    if (status === 'REVOKED') throw new Error('Access was revoked by the administrator.');
    await updateDoc(ref, {
      status: 'PENDING',
      adultConfirmed: true,
      birthYear: year,
      note: cleanNote,
      requestedAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  } else {
    await setDoc(ref, {
      userId: uid,
      displayName: cleanName,
      email: cleanEmail,
      status: 'PENDING',
      adultConfirmed: true,
      birthYear: year,
      note: cleanNote,
      requestedAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }

  await logVaultEvent(cleanName, 'REQUESTED', 'Submitted 18+ Vault membership request');
}

export async function adminApproveVaultRequest(req, adminNote = '') {
  const adminEmail = String(auth.currentUser?.email || APP_CONFIG.adminEmail).slice(0, 120);
  const cleanName = String(req.displayName || 'Member').trim().slice(0, 80) || 'Member';
  const batch = writeBatch(db);

  batch.update(doc(db, 'vault_requests', req.userId), {
    status: 'APPROVED',
    reviewedBy: adminEmail,
    reviewedAt: serverTimestamp(),
    adminNote: String(adminNote || '').trim().slice(0, 400),
    updatedAt: serverTimestamp()
  });

  const memberRef = doc(db, 'vault_members', req.userId);
  const existingMember = await getDoc(memberRef);
  if (existingMember.exists()) {
    batch.update(memberRef, {
      displayName: cleanName,
      email: String(req.email || '').trim().slice(0, 120),
      status: 'ACTIVE',
      approvedBy: adminEmail,
      updatedAt: serverTimestamp()
    });
  } else {
    batch.set(memberRef, {
      userId: req.userId,
      displayName: cleanName,
      email: String(req.email || '').trim().slice(0, 120),
      status: 'ACTIVE',
      approvedBy: adminEmail,
      approvedAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }

  await batch.commit();
  await logVaultEvent(adminEmail, 'APPROVED', `Approved ${cleanName} for The Vault`);
}

export async function adminRejectVaultRequest(req, adminNote = '') {
  const adminEmail = String(auth.currentUser?.email || APP_CONFIG.adminEmail).slice(0, 120);
  await updateDoc(doc(db, 'vault_requests', req.userId), {
    status: 'REJECTED',
    reviewedBy: adminEmail,
    reviewedAt: serverTimestamp(),
    adminNote: String(adminNote || '').trim().slice(0, 400),
    updatedAt: serverTimestamp()
  });
  await logVaultEvent(adminEmail, 'REJECTED', `Rejected request from ${String(req.displayName || 'Member').slice(0, 80)}`);
}

export async function adminRevokeVaultMember(userId, displayName, adminNote = '') {
  const adminEmail = String(auth.currentUser?.email || APP_CONFIG.adminEmail).slice(0, 120);
  const batch = writeBatch(db);
  batch.update(doc(db, 'vault_members', userId), {
    status: 'REVOKED',
    revokedAt: serverTimestamp(),
    revokedBy: adminEmail,
    updatedAt: serverTimestamp()
  });
  const reqRef = doc(db, 'vault_requests', userId);
  if ((await getDoc(reqRef)).exists()) {
    batch.update(reqRef, {
      status: 'REVOKED',
      reviewedBy: adminEmail,
      reviewedAt: serverTimestamp(),
      adminNote: String(adminNote || '').trim().slice(0, 400),
      updatedAt: serverTimestamp()
    });
  }
  await batch.commit();
  await logVaultEvent(adminEmail, 'REVOKED', `Revoked Vault membership for ${String(displayName || 'Member').slice(0, 80)}`);
}

export async function adminSaveVaultItem(item) {
  const adminEmail = String(auth.currentUser?.email || APP_CONFIG.adminEmail).slice(0, 120);
  const title = String(item.title || '').trim();
  const description = String(item.description || '').trim();
  const category = String(item.category || 'Documentary').trim().slice(0, 48) || 'Documentary';
  const durationMinutes = Math.max(1, Math.min(600, Math.round(Number(item.durationMinutes) || 10)));
  const videoUrl = String(item.videoUrl || '').trim();
  const thumbnailUrl = String(item.thumbnailUrl || '').trim();
  const ageRating = item.ageRating === '18+ Licensed' ? '18+ Licensed' : 'PG-13';

  if (title.length < 2) throw new Error('Title must be at least 2 characters.');
  if (description.length < 4) throw new Error('Description must be at least 4 characters.');
  if (!isSafeHttpsUrl(videoUrl)) throw new Error('Video URL must start with https:// and contain no spaces.');
  if (thumbnailUrl && !isSafeHttpsUrl(thumbnailUrl)) throw new Error('Thumbnail URL must be empty or start with https://.');
  if (!item.licenseConfirmed) throw new Error('You must confirm copyright/licensing permission for this video.');

  const payload = {
    title: title.slice(0, 120),
    description: description.slice(0, 1000),
    category,
    durationMinutes,
    thumbnailUrl,
    videoUrl,
    ageRating,
    published: Boolean(item.published),
    licenseConfirmed: true,
    updatedAt: serverTimestamp()
  };

  if (item.id) {
    await updateDoc(doc(db, 'vault_items', sanitizeDocId(item.id)), payload);
  } else {
    await setDoc(doc(collection(db, 'vault_items')), { ...payload, createdAt: serverTimestamp() });
  }
  await logVaultEvent(adminEmail, 'CONTENT_ADDED', `Saved Vault title: ${title.slice(0, 80)}`);
}

export async function adminDeleteVaultItem(itemId, title = '') {
  const adminEmail = String(auth.currentUser?.email || APP_CONFIG.adminEmail).slice(0, 120);
  await deleteDoc(doc(db, 'vault_items', itemId));
  await logVaultEvent(adminEmail, 'CONTENT_REMOVED', `Removed Vault title: ${String(title).slice(0, 80)}`);
}

// =========================================================================
// --- CURRENT AFFAIRS CHALLENGE (Verified Nigerian & World Question Bank) ---
// =========================================================================

// IMPORTANT: Always include where('published', '==', true) so Firestore rules allow list for players.
export function observePublishedCurrentAffairs(onData, onError) {
  const q = query(collection(db, 'current_affairs_questions'), where('published', '==', true));
  return onSnapshot(q, (snap) => {
    const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    rows.sort((a, b) => String(b.lastVerifiedDate || '').localeCompare(String(a.lastVerifiedDate || '')));
    onData(rows);
  }, onError);
}

export function observeAllCurrentAffairsAdmin(onData, onError) {
  return onSnapshot(collection(db, 'current_affairs_questions'), (snap) => {
    const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    rows.sort((a, b) => String(b.lastVerifiedDate || '').localeCompare(String(a.lastVerifiedDate || '')));
    onData(rows);
  }, onError);
}

export async function adminSaveCurrentAffairsQuestion(q) {
  if (!(await hasAdminRoleInDatabase())) {
    throw new Error('Administrator authorization required to manage Current Affairs questions.');
  }
  const prompt = String(q.prompt || '').trim();
  const options = Array.isArray(q.options) ? q.options.map((o) => String(o || '').trim()) : [];
  const correctIndex = Math.round(Number(q.correctIndex));
  const category = String(q.category || '').trim();
  const subCategory = String(q.subCategory || '').trim();
  const difficulty = String(q.difficulty || 'EASY').toUpperCase();
  const explanation = String(q.explanation || '').trim();
  const publicationDate = String(q.publicationDate || '').trim();
  const lastVerifiedDate = String(q.lastVerifiedDate || '').trim();
  const sourceName = String(q.sourceName || '').trim();
  const sourceUrl = String(q.sourceUrl || '').trim();

  if (prompt.length < 8) throw new Error('Question prompt must be at least 8 characters.');
  if (options.length !== 4 || options.some((o) => !o)) throw new Error('Exactly 4 non-empty answer options are required.');
  if (!Number.isInteger(correctIndex) || correctIndex < 0 || correctIndex > 3) throw new Error('Select a valid correct option (A–D).');
  if (![CA_CONSTANTS.CATEGORY_NIGERIA, CA_CONSTANTS.CATEGORY_WORLD].includes(category)) throw new Error('Select a valid main category.');
  if (!subCategory) throw new Error('Select a subcategory.');
  if (!['EASY', 'MEDIUM', 'HARD'].includes(difficulty)) throw new Error('Select Easy, Medium, or Hard difficulty.');
  if (explanation.length < 4) throw new Error('Explanation must be at least 4 characters.');
  if (!isIsoDate(publicationDate)) throw new Error('Publication date must use YYYY-MM-DD format.');
  if (!isIsoDate(lastVerifiedDate)) throw new Error('Last-verified date must use YYYY-MM-DD format.');
  if (sourceName.length < 2) throw new Error('Reliable source name is required.');
  if (!isSafeHttpsUrl(sourceUrl)) throw new Error('Source URL must start with https:// and contain no spaces.');

  const payload = {
    prompt: prompt.slice(0, 500),
    options: options.map((o) => o.slice(0, 200)),
    correctIndex,
    category,
    subCategory: subCategory.slice(0, 80),
    difficulty,
    explanation: explanation.slice(0, 800),
    timeSensitive: Boolean(q.timeSensitive),
    publicationDate,
    lastVerifiedDate,
    sourceName: sourceName.slice(0, 120),
    sourceUrl,
    published: Boolean(q.published),
    updatedAt: serverTimestamp()
  };

  if (q.id) {
    await updateDoc(doc(db, 'current_affairs_questions', sanitizeDocId(q.id)), payload);
  } else {
    await setDoc(doc(collection(db, 'current_affairs_questions')), { ...payload, createdAt: serverTimestamp() });
  }
}

export async function adminToggleCurrentAffairsPublished(id, published) {
  await updateDoc(doc(db, 'current_affairs_questions', sanitizeDocId(id)), {
    published: Boolean(published),
    updatedAt: serverTimestamp()
  });
}

export async function adminDeleteCurrentAffairsQuestion(id) {
  await deleteDoc(doc(db, 'current_affairs_questions', sanitizeDocId(id)));
}

export async function adminSeedCurrentAffairsBank() {
  if (!(await hasAdminRoleInDatabase())) {
    throw new Error('Administrator authorization required to sync the verified starter bank.');
  }
  const existingSnap = await getDocs(collection(db, 'current_affairs_questions'));
  const existingIds = new Set(existingSnap.docs.map((d) => d.id));
  const existingPrompts = new Set(existingSnap.docs.map((d) => String(d.data().prompt || '').trim().toLowerCase()));

  const writes = [];
  let skipped = 0;
  for (const item of CA_STARTER_BANK) {
    const id = sanitizeDocId(item.id);
    if (existingIds.has(id) || existingPrompts.has(item.prompt.trim().toLowerCase())) {
      skipped += 1;
      continue;
    }
    writes.push([doc(db, 'current_affairs_questions', id), {
      prompt: item.prompt,
      options: item.options,
      correctIndex: item.correctIndex,
      category: item.category,
      subCategory: item.subCategory,
      difficulty: item.difficulty,
      explanation: item.explanation,
      timeSensitive: Boolean(item.timeSensitive),
      publicationDate: item.publicationDate,
      lastVerifiedDate: item.lastVerifiedDate,
      sourceName: item.sourceName,
      sourceUrl: item.sourceUrl,
      published: Boolean(item.published),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }]);
  }

  for (let i = 0; i < writes.length; i += 400) {
    const batch = writeBatch(db);
    writes.slice(i, i + 400).forEach(([ref, payload]) => batch.set(ref, payload));
    await batch.commit();
  }

  const added = writes.length;
  return {
    added,
    skipped,
    summary: added === 0
      ? `Current Affairs bank is already synced (${skipped} existing questions preserved).`
      : `Synced ${added} verified Current Affairs questions (${skipped} existing preserved).`
  };
}


