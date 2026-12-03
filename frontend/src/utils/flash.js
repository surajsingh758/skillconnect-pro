const KEY = 'skillconnect.flash';
const MAX_AGE_MS = 5 * 60 * 1000;

export function setFlash(type, text) {
  sessionStorage.setItem(KEY, JSON.stringify({ type, text, at: Date.now() }));
}

export function readFlash() {
  try {
    const flash = JSON.parse(sessionStorage.getItem(KEY));
    return flash && Date.now() - flash.at < MAX_AGE_MS ? flash : null;
  } catch {
    return null;
  }
}

export function clearFlash() {
  sessionStorage.removeItem(KEY);
}