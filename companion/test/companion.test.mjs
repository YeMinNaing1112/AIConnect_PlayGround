import { after, before, test } from 'node:test'
import { once } from 'node:events'
import assert from 'node:assert/strict'
import { chromium } from 'playwright-core'
import { LOCAL_CONNECT_SOURCES } from '@tensorpass/aiconnect/local-connection'
import { localServer } from '../serve.mjs'

let browser, server, origin
const android = 'Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 Chrome/145.0.0.0 Mobile Safari/537.36'
const webview = android.replace('8)', '8; wv)')

before(async () => {
  server = localServer(0)
  await once(server, 'listening')
  origin = 'http://127.0.0.1:' + server.address().port
  browser = await chromium.launch({ executablePath: process.env.CHROME_BIN, headless: true })
})
after(async () => {
  server.close()
  await browser?.close()
})

async function open(t, { userAgent, setup, path = '/' } = {}) {
  const page = await browser.newPage({ userAgent, viewport: { width: 360, height: 780 } })
  page.setDefaultTimeout(5000)
  const errors = []
  page.on('pageerror', err => errors.push(err.message))
  await page.route('**/*', route => {
    if (new URL(route.request().url()).origin === origin) return route.continue()
    errors.push('Unexpected external request')
    return route.abort()
  })
  t.after(async () => {
    assert.deepEqual(errors, [])
    await page.close()
  })
  if (setup) await page.addInitScript(setup)
  await page.goto(origin + path)
  return page
}

test('Real SDK without a wallet reaches noWallet and keeps sending disabled', async t => {
  const page = await open(t)
  await page.waitForSelector('#status[data-kind="noWallet"]')
  assert.ok(await page.isDisabled('#send'))
  assert.ok(await page.isVisible('#install'))
  assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
  const policy = await page.locator('meta[http-equiv]').getAttribute('content')
  assert.equal(policy.split('connect-src ')[1].split(';')[0], LOCAL_CONNECT_SOURCES.join(' '))
  assert.ok(!policy.includes('*'))
})

test('Real SDK with Android Chromium signals offers a user-initiated handoff', async t => {
  const page = await open(t, { userAgent: android })
  await page.waitForSelector('#handover')
  assert.ok(await page.isDisabled('#send'))
  assert.equal(page.url(), origin + '/')
})

test('Real SDK with third-party WebView signals shows the Chrome fallback', async t => {
  const page = await open(t, { userAgent: webview })
  await page.waitForSelector('#status[data-kind="unsupported"]')
  assert.match(await page.textContent('#detail'), /Open in Chrome/)
  assert.ok(await page.isHidden('#handover'))
})

test('A page address with a query or fragment cannot be handed over', async t => {
  const page = await open(t, { userAgent: android, path: '/?ignored#draft' })
  await page.waitForSelector('#status[data-kind="unsupported"]')
  assert.ok(await page.isHidden('#handover'))
  assert.ok(await page.isDisabled('#prompt'))
})

test('Simulated Chrome loopback denial and permission recovery', async t => {
  const page = await open(t, { userAgent: android, setup: () => {
    window.permission = Object.assign(new EventTarget(), { state: 'denied' })
    navigator.permissions.query = async () => window.permission
  } })
  await page.waitForSelector('#status[data-kind="blocked"]')
  assert.ok(await page.isHidden('#handover'))
  await page.evaluate(() => {
    window.permission.state = 'granted'
    window.permission.dispatchEvent(new Event('change'))
  })
  await page.waitForSelector('#handover')
})

// Test-only transport at the documented provider boundary. The production SDK is never replaced.
function mockWallet() {
  const link = { connected: true, providerName: 'TEST', model: 'fixture' }
  window.calls = []
  window.aiwallet = {
    isAIWallet: true, host: 'extension',
    onLink(callback) { window.link = callback; return () => {} },
    async request(method, params, emit, signal) {
      window.calls.push({ method, messages: params?.messages })
      if (method === 'status') return { connected: false }
      if (method === 'disconnect') return
      if (method === 'connect') {
        if (window.decline) throw { code: 'site_declined' }
        return link
      }
      if (method !== 'chat') throw Error('Unexpected method')
      if (window.fail) throw { code: 'provider_down', message: 'PRIVATE_DETAIL' }
      return new Promise(resolve => {
        signal.addEventListener('abort', () => { window.aborted = true })
        window.finish = () => {
          emit({ kind: 'text', delta: 'late' })
          resolve({ message: { role: 'assistant', content: '<b>fixture</b>' }, finishReason: 'stop' })
        }
        emit({ kind: 'text', delta: 'delta' })
        emit({ kind: 'text', delta: ' 2' })
      })
    }
  }
}

async function ask(page, text) {
  await page.fill('#prompt', text)
  await page.click('#send')
}

test('Mock wallet arriving late, approval, deltas, final text, single-prompt isolation and disconnect', async t => {
  const page = await open(t)
  await page.waitForSelector('#status[data-kind="noWallet"]')
  await page.evaluate(mockWallet)
  await page.evaluate(() => dispatchEvent(new CustomEvent('aiwallet:announce', { detail: window.aiwallet })))
  await page.click('#connect')
  await page.waitForSelector('#disconnect')
  await page.fill('#prompt', '   ')
  assert.ok(await page.isDisabled('#send'))
  await ask(page, ' first ')
  await page.waitForSelector('#stop')
  assert.equal(await page.textContent('#answer'), 'delta 2')
  assert.ok(await page.isDisabled('#prompt'))
  await page.evaluate(() => window.finish())
  assert.equal(await page.textContent('#answer'), '<b>fixture</b>')
  assert.equal(await page.locator('#answer b').count(), 0)
  await ask(page, 'second')
  assert.deepEqual(await page.evaluate(() => window.calls.at(-1).messages), [{ role: 'user', content: 'second' }])
  await page.click('#disconnect')
  await page.waitForSelector('#connect')
  assert.ok(await page.evaluate(() => window.aborted))
  assert.ok(await page.isHidden('#result'))
  assert.deepEqual(await page.evaluate(() => window.calls.map(c => c.method)), ['status', 'connect', 'chat', 'chat', 'disconnect'])
})

test('Mock wallet decline, retry, safe provider failure, stop and late event suppression', async t => {
  const page = await open(t, { setup: mockWallet })
  await page.evaluate(() => { window.decline = true })
  await page.click('#connect')
  await page.waitForSelector('#status[data-kind="error"]')
  assert.match(await page.textContent('#detail'), /declined/)
  await page.evaluate(() => { window.decline = false; window.fail = true })
  await page.click('#connect')
  await ask(page, 'fixture request')
  await page.waitForSelector('#error')
  assert.match(await page.textContent('#error'), /unavailable/)
  assert.ok(!(await page.textContent('body')).includes('PRIVATE_DETAIL'))
  assert.equal(await page.inputValue('#prompt'), 'fixture request')
  await page.evaluate(() => { window.fail = false })
  await page.click('#send')
  await page.click('#stop')
  await page.evaluate(() => window.finish())
  assert.ok(await page.evaluate(() => window.aborted))
  assert.equal(await page.textContent('#answer'), 'delta 2')
  await page.evaluate(() => window.link({ connected: false }))
  assert.equal(await page.inputValue('#prompt'), '')
  assert.ok(await page.isDisabled('#send'))
  assert.ok(await page.isHidden('#result'))
})
