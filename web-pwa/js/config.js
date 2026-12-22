// Hamzyorn Play PWA Configuration
// Shares the exact same Firebase project, Firestore database, user accounts, and security rules
// as the Hamzyorn Play native Android app.

export const APP_CONFIG = {
  appName: 'Hamzyorn Play',
  developer: 'HAMZYORN TECH',
  motto: 'Play. Learn. Compete.',
  adminEmail: 'aadamuhamza0391@gmail.com',
  supportEmail: 'support@hamzyorntech.com',
  version: '4.0'
};

// Firebase Web SDK configuration pointing to the existing project & named Firestore database.
// Note: Firebase Web API keys are public client identifiers protected by Firestore Security Rules
// and Firebase Authentication Authorized Domains.
export const FIREBASE_CONFIG = {
  apiKey: 'AIzaSyBqCWpGe9T1uRPkC50YigiMdggnoX8TSN0',
  authDomain: 'gen-lang-client-0653973263.firebaseapp.com',
  projectId: 'gen-lang-client-0653973263',
  storageBucket: 'gen-lang-client-0653973263.firebasestorage.app',
  messagingSenderId: '23205236075'
  // Optional: If you register a Web App inside Firebase Console, you can paste its appId below:
  // appId: '1:23205236075:web:YOUR_WEB_APP_ID'
};

export const FIRESTORE_DATABASE_ID = 'ai-studio-android-hamzyorn-fcb546f2-5726-422c-9e9f-82e65f7a6ab3';

export const GAME_KEYS = {
  MATH: 'math_challenge',
  GENERAL_KNOWLEDGE: 'general_knowledge',
  WORD_GUESS: 'word_guessing',
  MEMORY_MATCH: 'memory_matching',
  BRAIN_PUZZLE: 'brain_puzzle',
  NUMBER_PUZZLE: 'number_puzzle',
  REACTION_SPEED: 'reaction_speed',
  GEOGRAPHY: 'geography_challenge',
  SCIENCE: 'science_quiz',
  VOCABULARY: 'english_vocabulary'
};

export const DIFFICULTIES = {
  EASY: { key: 'EASY', label: 'Easy', multiplier: 1.0, timeSeconds: 60 },
  MEDIUM: { key: 'MEDIUM', label: 'Medium', multiplier: 1.5, timeSeconds: 45 },
  HARD: { key: 'HARD', label: 'Hard', multiplier: 2.0, timeSeconds: 35 }
};

export function calculateLevelFromXp(xp) {
  return Math.floor(Math.max(0, Number(xp) || 0) / 250) + 1;
}
