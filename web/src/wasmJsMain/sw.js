// Gradle supplies revision and assets from the production distribution.
const prefix = "persian-calendar:" + self.registration.scope + ":"
const cacheName = prefix + revision
const hashes = new Map(Object.entries(assets).map(([path, hash]) => [new URL(path, self.registration.scope).href, hash]))

self.addEventListener("install", event => {
    event.waitUntil((async () => {
        const cache = await caches.open(cacheName)
        const pending = new Map(hashes)
        for (const key of await caches.keys()) {
            if (!key.startsWith(prefix) || key === cacheName) continue
            for (const [url, hash] of pending) {
                const hit = await caches.match(url, { cacheName: key })
                if (!hit) continue
                const digest = await crypto.subtle.digest("SHA-256", await hit.clone().arrayBuffer())
                if (btoa(String.fromCharCode(...new Uint8Array(digest))) === hash) {
                    await cache.put(url, hit)
                    pending.delete(url)
                }
            }
        }
        await cache.addAll([...pending].map(([url, hash]) =>
            new Request(url, { cache: "reload", integrity: "sha256-" + hash })
        ))
    })())
})

self.addEventListener("message", event => {
    if (event.data === "skipWaiting") event.waitUntil(self.skipWaiting())
})

self.addEventListener("activate", event => {
    event.waitUntil((async () => {
        for (const key of await caches.keys()) {
            if (key.startsWith(prefix) && key !== cacheName) await caches.delete(key)
        }
        await self.clients.claim()
    })())
})

self.addEventListener("fetch", event => {
    if (event.request.method !== "GET") return
    const url = new URL(event.request.url)
    if (event.request.mode === "navigate") {
        url.hash = ""
        url.search = ""
        if (url.href === self.registration.scope) url.pathname += "index.html"
    }
    if (!hashes.has(url.href)) return
    event.respondWith(caches.match(url.href, { cacheName }).then(hit => hit || fetch(event.request)))
})
