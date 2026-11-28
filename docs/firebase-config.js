// Public Firebase Client Configuration for Manbaul Khairath Islamic College PWA
export const DEFAULT_FIREBASE_CONFIG = {
  apiKey: "AIzaSyCfwP9S_a4JmpzS6ZPu1sA0lYxVNfC9S8Q",
  authDomain: "gen-lang-client-0300974422.firebaseapp.com",
  projectId: "gen-lang-client-0300974422",
  storageBucket: "gen-lang-client-0300974422.firebasestorage.app",
  messagingSenderId: "476040620850",
  appId: "1:476040620850:android:9a52a8330ad15684cd452b"
};

export const FIRESTORE_DATABASE_ID = "ai-studio-android-manbaulk-c09c189d-b76f-4e61-b5ff-104bcd08e7cf";

export const BOOTSTRAPPED_ADMIN_EMAILS = [
  "muaathahamed04@gmail.com",
  "muaathahamed02@gmail.com"
];

export function getFirebaseConfig() {
  try {
    const raw = localStorage.getItem("mkic_web_firebase_config");
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed && parsed.apiKey && parsed.projectId) {
        return { ...DEFAULT_FIREBASE_CONFIG, ...parsed };
      }
    }
  } catch (_) {}
  return DEFAULT_FIREBASE_CONFIG;
}
