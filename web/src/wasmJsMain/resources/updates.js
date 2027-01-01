if ("serviceWorker" in navigator) {
    const workers = navigator.serviceWorker
    let initial = workers.controller
    let registration
    let status = "checking"
    let notify

    function report(value) {
        status = value
        notify?.(value)
    }

    function watchInstall() {
        const worker = registration.installing
        if (!worker) return
        if (workers.controller) report("downloading")
        worker.addEventListener("statechange", () => {
            if (worker.state === "installed" && registration.waiting) report("ready")
            if (worker.state === "redundant" && !registration.installing && !registration.waiting) report("failed")
        })
    }

    workers.addEventListener("controllerchange", () => {
        // First installation claims the page without changing the running version.
        initial ??= workers.controller
        report(workers.controller === initial ? "current" : "ready")
    })
    const registered = workers.register("./sw.js").then(result => {
        registration = result
        registration.addEventListener("updatefound", watchInstall)
        watchInstall()
    }).catch(() => report("failed"))

    window.checkCalendarUpdate = async callback => {
        notify = callback
        if (!callback) return
        report("checking")
        await registered
        if (!registration) return report("failed")
        if (registration.waiting || (initial && workers.controller !== initial)) return report("ready")
        if (registration.installing) {
            if (workers.controller) report("downloading")
            return
        }
        try {
            await registration.update()
            if (status === "checking" && !registration.installing) report("current")
        } catch {
            if (status === "checking") report("failed")
        }
    }

    window.restartCalendar = () => {
        if (!registration.waiting) return location.reload()
        workers.addEventListener("controllerchange", () => location.reload(), { once: true })
        registration.waiting.postMessage("skipWaiting")
    }
}
