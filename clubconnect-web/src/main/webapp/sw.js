// Service worker minimal : met en cache l'interface pour une ouverture rapide (PWA installable).
// Les appels /api ne sont jamais mis en cache.
const CACHE = 'clubconnect-v1';
const FICHIERS = ['./', 'index.html', 'style.css', 'app.js', 'icone.svg', 'manifest.webmanifest'];
self.addEventListener('install', e => e.waitUntil(caches.open(CACHE).then(c => c.addAll(FICHIERS))));
self.addEventListener('activate', e => e.waitUntil(
  caches.keys().then(cles => Promise.all(cles.filter(k => k !== CACHE).map(k => caches.delete(k))))));
self.addEventListener('fetch', e => {
  const url = new URL(e.request.url);
  if (e.request.method !== 'GET' || url.pathname.includes('/api/') || url.origin !== location.origin) return;
  e.respondWith(fetch(e.request).catch(() => caches.match(e.request)));
});
