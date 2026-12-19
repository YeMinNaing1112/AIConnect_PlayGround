import { createServer as http } from 'node:http'
import { createServer as https } from 'node:https'
import { readFileSync } from 'node:fs'
import { pathToFileURL } from 'node:url'

const types = new Map([
  ['index.html', 'text/html'], ['app.js', 'text/javascript'], ['style.css', 'text/css'],
  ['LICENSE', 'text/plain'], ['NOTICE', 'text/plain']
])

function serve(req, res) {
  const pathname = new URL(req.url, 'http://localhost').pathname
  const file = pathname === '/' ? 'index.html' : pathname.slice(1)
  if (!['GET', 'HEAD'].includes(req.method) || !types.has(file)) {
    res.writeHead(404).end()
    return
  }
  res.writeHead(200, {
    'Content-Type': types.get(file) + '; charset=utf-8',
    'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff',
    'Content-Security-Policy': "frame-ancestors 'none'",
    'Referrer-Policy': 'no-referrer',
    'Permissions-Policy': 'camera=(), microphone=(), geolocation=()'
  })
  res.end(readFileSync(new URL('./dist/' + file, import.meta.url)))
}

// No proxy, upload, request logging or externally reachable listener.
export function localServer(port, cert, key) {
  if (Boolean(cert) !== Boolean(key)) throw new Error('Set both TLS_CERT and TLS_KEY')
  const server = cert
    ? https({ cert: readFileSync(cert), key: readFileSync(key) }, serve)
    : http(serve)
  return server.listen(port, '127.0.0.1')
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const { TLS_CERT, TLS_KEY, PORT } = process.env
  const server = localServer(Number(PORT || (TLS_CERT ? 8443 : 4173)), TLS_CERT, TLS_KEY)
  server.once('listening', () => {
    console.log('Local companion: ' + (TLS_CERT ? 'https' : 'http') + '://127.0.0.1:' + server.address().port)
  })
}
