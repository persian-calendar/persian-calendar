// Run with node web/pwa-update.cjs using the same Playwright setup as smoke.cjs.
const assert = require("node:assert/strict")
const { readFileSync } = require("node:fs")
const { createServer } = require("node:http")
const { chromium } = require("playwright")

async function main() {
    const worker = readFileSync(__dirname + "/src/wasmJsMain/sw.js", "utf8")
    const shared = "a".repeat(20) + ".wasm"
    const changed = "b".repeat(20) + ".wasm"
    const requests = []
    let revision = 1
    const server = createServer((req, res) => {
        res.setHeader("Cache-Control", "no-store")
        if (req.url === "/sw.js") {
            res.setHeader("Content-Type", "text/javascript")
            const assets = [shared, "app.js", revision === 1 ? "c".repeat(20) + ".wasm" : changed]
            res.end(`const revision = ${revision}, assets = ${JSON.stringify(assets)}\n${worker}`)
        } else {
            requests.push(req.url)
            res.end(String(revision))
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
        revision++
        await page.evaluate(async () => {
            const registration = await navigator.serviceWorker.ready
            await registration.update()
            const update = registration.installing || registration.waiting
            while (update.state === "installing") {
                await new Promise(resolve => update.addEventListener("statechange", resolve, { once: true }))
            }
            if (update.state !== "installed") throw Error(update.state)
        })
        assert.equal(requests.filter(path => path === "/" + shared).length, 1)
        assert.equal(requests.filter(path => path === "/" + changed).length, 1)
        assert.equal(requests.filter(path => path === "/app.js").length, 2)
        const contents = await page.evaluate(async paths => {
            const cache = await caches.open("persian-calendar:" + location.href + ":2")
            return Promise.all(paths.map(async path => (await cache.match(path)).text()))
        }, [shared, changed, "app.js"])
        assert.deepEqual(contents, ["1", "2", "2"])
    } finally {
        await browser.close()
        server.close()
    }
}

main().catch(error => { console.error(error); process.exitCode = 1 })
