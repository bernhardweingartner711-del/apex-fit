// Copy only the reviewed, unmodified JPEGs into the release. Source revision is locked in the catalog.
import { readFileSync, mkdirSync, copyFileSync, statSync } from 'node:fs'
import { join } from 'node:path'
import { execFileSync } from 'node:child_process'
import { strict as assert } from 'node:assert'

const root = process.argv[2]
const assets = 'app/src/main/assets'
const lines = readFileSync(join(assets, 'exercise-photos.tsv'), 'utf8').trim().split(/\r?\n/)
const sha = lines[0].slice(2)
assert.equal(execFileSync('git', ['-C', root, 'rev-parse', 'HEAD'], {encoding: 'utf8'}).trim(), sha)
const source = JSON.parse(readFileSync(join(root, 'dist/exercises.json'), 'utf8'))
const byId = new Map(source.map(entry => [entry.id, entry]))
const rows = lines.filter(line => line && !line.startsWith('#'))
let size = 0
for (const row of rows) {
  const id = row.split('\t')[0]
  assert.match(id, /^[a-zA-Z0-9_-]+$/)
  const photos = byId.get(id)?.images
  assert.deepEqual(photos, [id + '/0.jpg', id + '/1.jpg'])
  mkdirSync(join(assets, 'exercises', id), {recursive: true})
  for (const photo of photos) {
    const file = join(root, 'exercises', photo)
    assert.equal(readFileSync(file).readUInt16BE(0), 0xffd8, photo)
    size += statSync(file).size
    copyFileSync(file, join(assets, 'exercises', photo))
  }
}
copyFileSync(join(root, 'LICENSE.md'), join(assets, 'exercise-photo-license.txt'))
console.log('Packaged ' + rows.length + ' exercise pairs (' + size + ' bytes)')
