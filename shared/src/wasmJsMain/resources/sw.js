// Tudástár service worker: az első látogatás után az app offline is működik.
// Stratégia: a gyorsítótárból azonnal válaszol, és a háttérben frissít (stale-while-revalidate),
// így egy új verzió a következő megnyitáskor jelenik meg.
const CACHE = "tudastar-v2"; // v2: a /tudastar/ alútvonalon (a gyökérbeli régi v1-et a gyökér sw.js törli)

self.addEventListener("install", event => {
    event.waitUntil(
        caches.open(CACHE).then(cache => cache.addAll(["./", "index.html", "manifest.webmanifest", "icons/icon-192.png"]))
            .then(() => self.skipWaiting())
    );
});

self.addEventListener("activate", event => {
    event.waitUntil(
        caches.keys()
            .then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k))))
            .then(() => self.clients.claim())
    );
});

self.addEventListener("fetch", event => {
    const request = event.request;
    if (request.method !== "GET" || new URL(request.url).origin !== self.location.origin) return;
    event.respondWith(
        caches.open(CACHE).then(async cache => {
            const cached = await cache.match(request, { ignoreSearch: true });
            const network = fetch(request)
                .then(response => {
                    if (response.ok) cache.put(request, response.clone());
                    return response;
                })
                .catch(() => cached);
            return cached || network;
        })
    );
});
