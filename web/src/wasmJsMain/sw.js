// Gradle supplies revision and assets from the production distribution.
const prefix = "persian-calendar:" + self.registration.scope + ":"
const cacheName = prefix + revision
const urls = new Set(assets.map(path => new URL(path, self.registration.scope).href))

self.addEventListener("install", event => {
    event.waitUntil((async () => {
        const cache = await caches.open(cacheName)
        const pending = new Set(urls)
        // Webpack includes the content hash in each Wasm filename.
        for (const key of await caches.keys()) {
            if (!key.startsWith(prefix) || key === cacheName) continue
            for (const url of pending) {
                if (!/\/[0-9a-f]{20}\.wasm$/.test(url)) continue
                const hit = await caches.match(url, { cacheName: key })
                if (hit) {
                    await cache.put(url, hit)
                    pending.delete(url)
                }
            }
        }
        await cache.addAll([...pending].map(url => new Request(url, { cache: "reload" })))
    })())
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
    if (!urls.has(url.href)) return
    event.respondWith(caches.match(url.href, { cacheName }).then(hit => hit || fetch(event.request)))
})
