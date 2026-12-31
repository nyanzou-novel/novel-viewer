const CACHE_NAME = 'my-novel-viewer-v1.5.2';
const ASSETS = [
  './',
  './index.html',
  './manifest.webmanifest',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/icon-maskable-512.png',
  './icons/apple-touch-icon.png',
  './lib/xlsx.full.min.js',
  './lib/mammoth.browser.min.js',
  './lib/pdf.min.mjs',
  './lib/pdf.worker.min.mjs'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.addAll(ASSETS))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(
        keys
          .filter((key) => key.startsWith('my-novel-viewer-') && key !== CACHE_NAME)
          .map((key) => caches.delete(key))
      ))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const request = event.request;
  if (request.method !== 'GET') return;
  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  if (request.mode === 'navigate') {
    const network = fetch(request).then((response) => {
      if (response && response.ok && !response.redirected) {
        const copy = response.clone();
        return caches.open(CACHE_NAME)
          .then((cache) => Promise.all([
            cache.put('./index.html', copy.clone()),
            cache.put('./', copy)
          ]))
          .catch(() => {})
          .then(() => response);
      }
      return response;
    });
    event.waitUntil(network.catch(() => {}));
    event.respondWith(network.catch(() => caches.match('./index.html')));
    return;
  }

  const cacheUpdate = caches.match(request).then((cached) => {
    const network = fetch(request).then((response) => {
      if (response && response.ok && !response.redirected) {
        const copy = response.clone();
        return caches.open(CACHE_NAME)
          .then((cache) => cache.put(request, copy))
          .catch(() => {})
          .then(() => response);
      }
      return response;
    }).catch((err) => {
      if (cached) return cached;
      throw err;
    });
    return { cached, network };
  });
  event.waitUntil(cacheUpdate.then(({ network }) => network).catch(() => {}));
  event.respondWith(cacheUpdate.then(({ cached, network }) => cached || network));
});
