import assert from 'node:assert/strict'
import { execFileSync, spawnSync } from 'node:child_process'
import { copyFileSync, mkdtempSync, readFileSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import test from 'node:test'
import { validateBpxContent } from './validate-bpx.mjs'
import { validateBpxSource } from '../../docs-site/.vitepress/theme/bpxValidator.ts'

const read = path => readFileSync(path, 'utf8')
const sample = JSON.parse(read('plugins/bpx-cookbook/three-material-skin.bpx.json'))

function check(source, code) {
  const report = validateBpxContent(source)
  const browser = validateBpxSource(source)
  for (const { issues } of [report, browser]) {
    const errors = issues.filter(i => i.severity === 'error').map(i => i.code)
    if (code) assert.ok(errors.includes(code), JSON.stringify(errors))
    else assert.deepEqual(errors, [])
  }
  return report
}

test('the published registry resolves to working cookbook examples', () => {
  const { extensions } = JSON.parse(read('plugins/bpx-cookbook/registry.json'))
  const context = read('docs-site/.vitepress/dist/llms-full.txt')
  assert.ok(context.includes(read('plugins/tools/bpx.d.ts')))
  assert.ok(extensions.length)
  for (const entry of extensions) {
    const filename = new URL(entry.downloadUrl).pathname.split('/').pop()
    const source = read('plugins/bpx-cookbook/' + filename)
    assert.ok(context.includes(source.trim()), filename)
    const { manifest } = check(source)
    assert.equal(manifest.id, entry.id)
    assert.deepEqual(manifest.mounts.map(m => m.slot), entry.slots)
  }
})

test('theme authoring keeps license, numeric tint bounds and QR preview', () => {
  for (const opacity of [0.08, 0.45, -1, 0.46, '0.24']) {
    const theme = structuredClone(sample)
    theme.skin.tokens.liquidGlass.tintOpacity = opacity
    const valid = typeof opacity === 'number' && opacity >= 0.08 && opacity <= 0.45
    const report = check(JSON.stringify(theme), valid ? null : 'GLASS_OPACITY_RANGE')
    if (valid) assert.ok(report.withinQrBudget && report.previewUri)
  }
  check(JSON.stringify({ ...sample, licenseNote: ' ' }), 'SKIN_LICENSE_REQUIRED')
  check(JSON.stringify({ ...sample, skin: undefined }), 'MISSING_SKIN')
})

test('the theme scaffold ships the same declarations as the authoring site', t => {
  const dir = mkdtempSync(join(tmpdir(), 'bpx-'))
  t.after(() => rmSync(dir, { recursive: true, force: true }))
  const dest = join(dir, 'sample')
  execFileSync(process.execPath, ['plugins/tools/create-bpx.mjs', 'example.test.tide', '--slot=theme.skin', dest])
  assert.equal(read(join(dest, 'bpx.d.ts')), read('plugins/tools/bpx.d.ts'))
  check(read(join(dest, 'tide.bpx.json')))
})

test('the scaffold exposes only the Android bridge and skin surfaces', () => {
  const base = 'app/src/main/java/com/android/bilix/app/core/plugin/'
  const types = read('plugins/tools/bpx.d.ts')
  const bridge = read(base + 'bpx/BpxSandboxRuntime.kt').split('globalThis.BiliPai = {')[1].split('$userScript')[0]
  const declared = [...types.matchAll(/^  (?:const|function) (\w+)/gm)].map(m => m[1])
  const fields = [...bridge.matchAll(/^([ \t]*)(\w+):/gm)]
  const runtime = fields.filter(m => m[1] === fields[0][1]).map(m => m[2])
  assert.deepEqual(declared.sort(), runtime.sort())
  const surfaces = read(base + 'skin/UiSkinModels.kt').split('enum class UiSkinSurface {')[1].split('}')[0]
  const supported = types.split('surfaces?: Array<')[1].split('>')[0]
  assert.deepEqual(supported.match(/[A-Z_]+/g)?.sort(), surfaces.match(/[A-Z_]+/g)?.sort())
})

test('the CLI validates input from paths containing spaces', t => {
  const dir = mkdtempSync(join(tmpdir(), 'bpx cli '))
  t.after(() => rmSync(dir, { recursive: true, force: true }))
  const cli = join(dir, 'validate-bpx.mjs')
  copyFileSync('plugins/tools/validate-bpx.mjs', cli)
  const result = spawnSync(process.execPath, [cli, 'plugins/bpx-cookbook/registry.json', '--json'], { encoding: 'utf8' })
  assert.equal(result.status, 1)
  assert.equal(JSON.parse(result.stdout).ok, false)
})
