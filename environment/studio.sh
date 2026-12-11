# Variables of the video tools. Non-interactive shells read this file through BASH_ENV.

# The system browser; nothing may download another one.
export HYPERFRAMES_BROWSER_PATH=/usr/lib/chromium/chrome-headless-shell
export PUPPETEER_EXECUTABLE_PATH=/usr/lib/chromium/chrome-headless-shell
export PUPPETEER_SKIP_DOWNLOAD=true
# Android does not offer the kernel features the browser's own sandbox needs.
export HYPERFRAMES_CHROME_SANDBOX=0

export HYPERFRAMES_NO_TELEMETRY=1
# The app decides when to update the tools.
export HYPERFRAMES_NO_UPDATE_CHECK=1
