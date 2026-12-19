import { copyFile, mkdir, readFile, writeFile } from 'node:fs/promises'
import { build } from 'esbuild'
import { LOCAL_CONNECT_SOURCES } from '@tensorpass/aiconnect/local-connection'

const sdk = 'node_modules/@tensorpass/aiconnect'
const { version } = JSON.parse(await readFile(sdk + '/package.json', 'utf8'))
await mkdir('dist', { recursive: true })
await build({
  entryPoints: ['src/main.js'], outfile: 'dist/app.js', bundle: true,
  format: 'esm', target: 'es2022', minify: true, legalComments: 'inline', logLevel: 'info'
})
const template = await readFile('src/index.html', 'utf8')
await writeFile('dist/index.html', template
  .replace('__SOCKETS__', LOCAL_CONNECT_SOURCES.join(' '))
  .replace('__VERSION__', version))
await copyFile('src/style.css', 'dist/style.css')
for (const file of ['LICENSE', 'NOTICE']) await copyFile(sdk + '/' + file, 'dist/' + file)

// Derive the HTTP policy from the same template so meta and Pages headers agree.
const policy = template.match(/http-equiv="Content-Security-Policy" content="([^"]+)"/)[1]
  .replace('__SOCKETS__', LOCAL_CONNECT_SOURCES.join(' '))
await writeFile('dist/_headers', [
  '/*',
  '  Content-Security-Policy: ' + policy + "; frame-ancestors 'none'",
  '  X-Content-Type-Options: nosniff',
  '  Referrer-Policy: no-referrer',
  '  Permissions-Policy: camera=(), microphone=(), geolocation=()',
  '  Cache-Control: no-store',
  ''
].join('\n'))
