// Exhaustive calendar round trips block the browser event loop while checking centuries of dates.
config.client.mocha = { timeout: 120000 };
config.pingTimeout = 120000;
config.browserNoActivityTimeout = 120000;
