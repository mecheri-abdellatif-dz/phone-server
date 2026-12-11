// Generates docs/status.json: a machine-readable snapshot of what is open, so development can be
// resumed from any machine or agent without reading the whole ledgers.
// Run from the repository root: node tools/handoff.mjs
import fs from 'node:fs';

const read = f => (fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '');
const version = (read('version.properties').match(/VERSION_NAME=(.+)/) || [, '?'])[1].trim();

function roadmapItems() {
  const out = [];
  for (const line of read('docs/ROADMAP.md').split('\n')) {
    const m = /^- \[([ ~])\] (.+)$/.exec(line.trim());
    if (m) out.push({ state: m[1] === '~' ? 'partial' : 'open', text: m[2].slice(0, 240) });
  }
  return out;
}

function openNotes() {
  const text = read('docs/NOTES.md');
  const out = [];
  let release = '';
  let title = '';
  let status = '';
  for (const line of text.split('\n')) {
    const h = /^## (.+)$/.exec(line);
    if (h) { release = h[1]; continue; }
    const t = /^### (.+)$/.exec(line);
    if (t) { if (title && status && /^(Open|Fixed — needs device check)/.test(status)) out.push({ release, title, status }); title = t[1]; status = ''; continue; }
    const s = /^- \*\*Status:\*\* (.+)$/.exec(line);
    if (s) status = s[1].slice(0, 200);
  }
  if (title && status && /^(Open|Fixed — needs device check)/.test(status)) out.push({ release, title, status });
  return out;
}

const status = {
  version,
  generatedAt: new Date().toISOString(),
  branch: 'my-main',
  resume: 'Read docs/HANDOFF.md for the full narrative; this file is the machine-readable index.',
  roadmap: roadmapItems(),
  notesNeedingCheck: openNotes(),
};
fs.writeFileSync('docs/status.json', JSON.stringify(status, null, 2) + '\n');
console.log(`docs/status.json: ${status.roadmap.length} roadmap items, ${status.notesNeedingCheck.length} notes to check, version ${version}`);