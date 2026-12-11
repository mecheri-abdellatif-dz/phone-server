'use strict';
// Guards docs/status.json: the machine-readable resume index must stay parseable and in step with
// the ledgers it summarises (version.properties, ROADMAP.md, NOTES.md, releases/).
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.join(__dirname, '..');
const read = f => fs.readFileSync(path.join(root, f), 'utf8');
const status = () => JSON.parse(read('docs/status.json'));

test('status.json parses and names the shipped version', () => {
  const s = status();
  const version = /VERSION_NAME=(.+)/.exec(read('version.properties'))[1].trim();
  assert.equal(s.version, version, 'run `node tools/handoff.mjs` after bumping version.properties');
  assert.equal(s.branch, 'my-main');
  assert.match(s.resume, /HANDOFF\.md/);
});

test('every roadmap item the index lists is real and shaped', () => {
  const s = status();
  assert.ok(Array.isArray(s.roadmap) && s.roadmap.length > 0);
  for (const item of s.roadmap) {
    assert.ok(['open', 'partial'].includes(item.state), `bad state: ${item.state}`);
    assert.ok(item.text.length > 3 && item.text.length <= 260);
  }
  // Counts must match the list they describe, or the summary lies.
  assert.equal(s.counts.roadmapOpen, s.roadmap.filter(i => i.state === 'open').length);
  assert.equal(s.counts.roadmapPartial, s.roadmap.filter(i => i.state === 'partial').length);
});

test('only open or device-check notes are listed, and they exist in NOTES.md', () => {
  const s = status();
  assert.equal(s.counts.notesNeedingCheck, s.notesNeedingCheck.length);
  const notes = read('docs/NOTES.md');
  for (const n of s.notesNeedingCheck) {
    assert.match(n.status, /^(Open|Fixed — needs device check)/);
    assert.ok(notes.includes(n.title), `note missing from NOTES.md: ${n.title}`);
  }
});

test('the latest release notes it names exist', () => {
  const s = status();
  assert.match(s.latestRelease, /^v\d+\.\d+\.\d+\.md$/);
  assert.ok(fs.existsSync(path.join(root, 'docs/releases', s.latestRelease)));
  const newest = fs.readdirSync(path.join(root, 'docs/releases'))
    .filter(f => /^v\d+\.\d+\.\d+\.md$/.test(f))
    .sort((a, b) => a.localeCompare(b, undefined, { numeric: true })).at(-1);
  assert.equal(s.latestRelease, newest, 'regenerate with `node tools/handoff.mjs`');
});

test('the generator and the index agree', () => {
  // A hand-edited index would drift; the generator is the only writer.
  const before = read('docs/status.json');
  require('node:child_process').execFileSync(process.execPath, ['tools/handoff.mjs'], { cwd: root });
  const after = read('docs/status.json');
  const a = JSON.parse(before), b = JSON.parse(after);
  assert.deepEqual(a.roadmap, b.roadmap);
  assert.deepEqual(a.notesNeedingCheck, b.notesNeedingCheck);
  assert.equal(a.version, b.version);
});