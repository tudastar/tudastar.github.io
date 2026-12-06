// Régebben a gyökérben a Tudástár futott a saját service workerével (gyorsítótár: tudastar-v1).
// Ez a „kikapcsoló” worker lecseréli, törli a régi gyorsítótárat és leiratkozik, hogy a
// visszatérő látogatók is az új útválasztót lássák. A Tudástár most a /tudastar/ alatt fut, saját workerrel.
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', event => {
  event.waitUntil((async () => {
    await caches.delete('tudastar-v1');
    await self.registration.unregister();
    const clients = await self.clients.matchAll({ type: 'window' });
    for (const c of clients) c.navigate(c.url).catch(() => {});
  })());
});
