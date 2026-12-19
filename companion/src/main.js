import { AiConnect, androidBrowserOf } from '@tensorpass/aiconnect'

const element = id => document.getElementById(id)
const connect = element('connect')
const handover = element('handover')
const disconnect = element('disconnect')
const install = element('install')
const reload = element('reload')
const input = element('prompt')
const send = element('send')
const stop = element('stop')
const result = element('result')
const title = element('response-title')
const answer = element('answer')

function status(kind, label, detail) {
  element('status').dataset.kind = kind
  element('status').textContent = label
  element('detail').textContent = detail
}

function showError(message = '') {
  element('error').textContent = message
  element('error').hidden = !message
}

// The SDK hands the current address to the phone. Never forward a query or fragment.
function plainAddress() {
  return location.href === location.origin + location.pathname && window.top === window
}

function canHandOver() {
  try {
    return plainAddress() && !!(crypto.subtle && window.WebSocket && window.sessionStorage)
  } catch {
    return false
  }
}

function noWallet(client) {
  const route = client.walletRoute
  if (androidBrowserOf(navigator.userAgent, navigator.platform) === 'webview') {
    status('unsupported', 'Wallet unavailable in this WebView',
      'In the Android Browser tab, tap AI Connect and choose Open in Chrome. The preview Wallet cannot authorize this page.')
  } else if (route.kind === 'androidApp') {
    if (!canHandOver()) {
      status('unsupported', 'Handoff unavailable', 'Open the HTTPS page directly in Chrome with tab storage enabled.')
    } else if (client.localAccess === 'denied') {
      status('blocked', 'Device access blocked', 'In Chrome, open Site controls → Permissions → Apps on device and allow access for this site.')
    } else {
      status('noWallet', 'Continue with TensorPass',
        'Open the official app and approve this site. To stay in Chrome, allow access to apps on this device when prompted.')
      handover.hidden = false
    }
  } else {
    status('noWallet', 'No wallet detected', 'Use a supported AI Wallet extension or the official TensorPass browser, then check again.')
    install.href = route.kind === 'install' ? route.url : client.installUrl
    install.hidden = false
  }
  reload.hidden = false
}

function failureText(code) {
  switch (code) {
    case 'site_declined': return 'Approval declined. Connect again when you are ready.'
    case 'wallet_locked': return 'Unlock AI Wallet and try again.'
    case 'wallet_window_closed': return 'Approval window closed. Try connecting again.'
    case 'no_account': case 'account_removed': case 'account_signed_out':
      return 'Choose an available account in AI Wallet and try again.'
    case 'site_not_connected': case 'approval_needed': return 'Check this site’s approval in AI Wallet, then reload.'
    case 'provider_down': case 'provider_unreachable': return 'Provider unavailable. Try again later.'
    case 'account_limit': case 'site_daily_limit': return 'Usage limit reached. Check your account in AI Wallet.'
    default: return 'Check the wallet and your connection before trying again.'
  }
}

function start(client) {
  let session
  let pending = false
  let request = null
  let handoverStarted = false

  function controls() {
    for (const button of [connect, handover, disconnect]) button.disabled = pending
    input.disabled = !session || pending || !!request
    send.disabled = input.disabled || !input.value.trim()
    send.hidden = !!request
    stop.hidden = !request
    element('clear').hidden = !!request
    result.setAttribute('aria-busy', String(!!request))
  }

  function cancel() {
    if (!request) return
    const old = request
    request = null
    old.abort()
    title.textContent = 'Stopped'
    controls()
  }

  function clear() {
    answer.textContent = ''
    result.hidden = true
    showError()
  }

  function render() {
    const state = client.state
    const next = state.status === 'connected' && !state.account ? state.session : null
    if (session && next !== session) {
      cancel()
      clear()
      input.value = ''
    }
    session = next
    for (const item of [connect, handover, install, disconnect, reload]) item.hidden = true
    switch (state.status) {
      case 'checking':
        status('checking', 'Looking for AI Wallet…', 'Checking this site’s approval.')
        break
      case 'noWallet':
        noWallet(client)
        if (handoverStarted && !handover.hidden) {
          element('detail').textContent = 'Waiting for the official app. Approve this site there, then return to this tab. If it did not open, try again.'
        }
        break
      case 'disconnected':
        status('disconnected', 'Wallet detected', 'Connect to request approval for this site in AI Wallet.')
        connect.hidden = false
        break
      case 'connecting':
        status('connecting', 'Waiting for approval', 'Approve or decline this site in AI Wallet.')
        break
      case 'error':
        status('error', 'Connection failed', failureText(state.code))
        connect.hidden = reload.hidden = false
        break
      case 'connected':
        if (session) {
          const host = { extension: 'Browser extension', local: 'TensorPass app on this device', app: 'TensorPass browser' }[client.walletHost]
          status('connected', 'Connected · ' + state.providerName,
            [host || 'AI Wallet', state.model].filter(Boolean).join(' · '))
          disconnect.hidden = false
          break
        }
        // Existing web-account sessions are outside this wallet-only demo.
        status('unsupported', 'Web account detected', 'Use a dedicated origin with AI Wallet. This demo only sends through the wallet.')
        break
      default:
        status('unsupported', 'Wallet required', 'Web sign-in is unavailable in this demo.')
    }
    controls()
  }

  async function perform(action) {
    if (pending) return
    pending = true
    showError()
    controls()
    try {
      await action()
    } catch {
      handoverStarted = false
      showError('The wallet action failed. Check your browser permissions and try again.')
    } finally {
      pending = false
      render()
    }
  }

  connect.onclick = () => perform(() => client.connect())
  disconnect.onclick = () => perform(() => {
    cancel()
    return client.disconnect()
  })
  handover.onclick = () => perform(() => {
    if (!canHandOver() || client.localAccess === 'denied') return
    handoverStarted = true
    return client.handOverToApp()
  })
  reload.onclick = () => location.reload()
  input.oninput = controls
  stop.onclick = cancel
  element('clear').onclick = clear

  element('ask').onsubmit = async event => {
    event.preventDefault()
    const question = input.value.trim()
    if (!question || pending || request || !session || client.state.session !== session) return
    const active = new AbortController()
    request = active
    clear()
    result.hidden = false
    title.textContent = 'Waiting for a response…'
    controls()
    try {
      const response = await session.chat({
        messages: [{ role: 'user', content: question }],
        signal: active.signal,
        onText(delta) {
          if (request !== active) return
          title.textContent = 'Receiving response…'
          answer.append(document.createTextNode(delta))
        }
      })
      if (request !== active) return
      if (response.message.content) answer.textContent = response.message.content
      title.textContent = response.finishReason === 'length' ? 'Response · length limit reached' : 'Response'
      if (!answer.textContent) showError('The provider returned no text.')
      input.value = ''
    } catch (error) {
      if (request !== active) return
      if (error?.status === 499 || error?.name === 'AbortError') title.textContent = 'Stopped'
      else {
        title.textContent = 'Response interrupted'
        showError(failureText(error?.code))
      }
    } finally {
      if (request === active) {
        request = null
        controls()
      }
    }
  }

  render()
  client.subscribe(() => {
    handoverStarted = false
    showError()
    render()
  })
  client.onLocalAccessChange(render)
  window.addEventListener('pagehide', cancel)
}

if (!plainAddress() || !window.isSecureContext || !['https:', 'http:'].includes(location.protocol)) {
  status('unsupported', 'Open the demo directly', 'Use the trusted HTTPS address or localhost, without a query string or fragment.')
} else {
  try {
    start(new AiConnect())
  } catch {
    status('error', 'Wallet discovery unavailable', 'Check browser storage and JavaScript permissions, then reload.')
  }
}
