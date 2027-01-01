// Run with node web/pwa-update.cjs using the same Playwright setup as smoke.cjs.
const assert = require("node:assert/strict")
const { createHash } = require("node:crypto")
const { readFileSync } = require("node:fs")
const { createServer } = require("node:http")
const { chromium } = require("playwright")

async function main() {
    const worker = readFileSync(__dirname + "/src/wasmJsMain/sw.js", "utf8")
    const files = { "engine.wasm": "engine", "font.ttf": "font", "app.js": "old", "icon.png": "icon" }
    const requests = []
    let revision = 1
    const server = createServer((req, res) => {
        res.setHeader("Cache-Control", "no-store")
        if (req.url === "/sw.js") {
            res.setHeader("Content-Type", "text/javascript")
            const assets = Object.fromEntries(Object.entries(files).map(([path, body]) =>
                [path, createHash("sha256").update(body).digest("base64")]
            ))
            res.end(`const revision = ${revision}, assets = ${JSON.stringify(assets)}\n${worker}`)
        } else {
            requests.push(req.url)
            res.end(revision === 2 && req.url === "/app.js" ? "stale" : files[req.url.slice(1)] || "test")
        }
    })
    const browser = await chromium.launch({ channel: process.env.BROWSER_CHANNEL })
    try {
        await new Promise(resolve => server.listen(0, "127.0.0.1", resolve))
        const page = await browser.newPage()
        await page.goto("http://127.0.0.1:" + server.address().port)
        await page.evaluate(async () => {
            await navigator.serviceWorker.register("/sw.js")
            await navigator.serviceWorker.ready
        })
        await page.evaluate(async () => {
            const cache = await caches.open("persian-calendar:" + location.href + ":1")
            await cache.delete("icon.png")
        })
        files["app.js"] = "new"
        const updateWorker = () => page.evaluate(async () => {
            const registration = await navigator.serviceWorker.ready
            await registration.update()
            const update = registration.installing || registration.waiting
            while (update.state === "installing") {
                await new Promise(resolve => update.addEventListener("statechange", resolve, { once: true }))
            }
            return update.state
        })
        revision++
        assert.equal(await updateWorker(), "redundant")
        assert.equal(await page.evaluate(async () => (await fetch("app.js")).text()), "old")
        requests.length = 0
        revision++
        assert.equal(await updateWorker(), "installed")
        assert.deepEqual(requests.sort(), ["/app.js", "/icon.png"])
        const contents = await page.evaluate(async paths => {
            const cache = await caches.open("persian-calendar:" + location.href + ":3")
            return Promise.all(paths.map(async path => (await cache.match(path)).text()))
        }, Object.keys(files))
        assert.deepEqual(contents, Object.values(files))
    } finally {
        await browser.close()
        server.close()
    }
}

main().catch(error => { console.error(error); process.exitCode = 1 })
