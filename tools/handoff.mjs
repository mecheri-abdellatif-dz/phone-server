// Generates docs/status.json: a machine-readable snapshot of what is open, so development can be
// resumed from any machine or agent without reading the whole ledgers.
// Run from the repository root: node tools/handoff.mjs
import fs from 'node:fs';

const read = f => (fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '');
const lines = f => read(f).split(/\r?\n/);
const version = (read('version.properties').match(/VERSION_NAME=(.+)/) || [, '?'])[1].trim();

/** Open and partial items from the roadmap, with their section. */
function roadmapItems() {
  const out = [];
  let section = '';
  for (const line of lines('docs/ROADMAP.md')) {
    const h = /^## (.+)$/.exec(line);
    if (h) section = h[1];
    const m = /^- \[([ ~])\] (.+)$/.exec(line.trim());
    if (m) out.push({ section, state: m[1] === '~' ? 'partial' : 'open', text: m[2].slice(0, 260) });
  }
  return out;
}

/** Notes whose status is still open or awaiting a device check. */
function openNotes() {
  const out = [];
  let release = '';
  let title = '';
  let status = '';
  const flush = () => {
    if (title && status && /^(Open|Fixed — needs device check)/.test(status)) out.push({ release, title, status });
  };
  for (const line of lines('docs/NOTES.md')) {
    const h = /^## (.+)$/.exec(line);
    if (h) { release = h[1].trim(); continue; }
    const t = /^### (.+)$/.exec(line);
    if (t) { flush(); title = t[1].trim(); status = ''; continue; }
    const s = /^- \*\*Status:\*\* (.+)$/.exec(line);
    if (s) status = s[1].trim().slice(0, 220);
  }
  flush();
  return out;
}

/** The newest published release notes file. */
function latestRelease() {
  const dir = 'docs/releases';
  if (!fs.existsSync(dir)) return null;
  const files = fs.readdirSync(dir).filter(f => /^v\d+\.\d+\.\d+\.md$/.test(f))
    .sort((a, b) => a.localeCompare(b, undefined, { numeric: true }));
  return files.at(-1) ?? null;
}

const status = {
  version,
  branch: 'my-main',
  generatedAt: new Date().toISOString(),
  resume: 'Read docs/HANDOFF.md for the narrative, then this file for the index. Re-run `node tools/handoff.mjs` after changing the ledgers.',
  counts: {},
  roadmap: roadmapItems(),
  notesNeedingCheck: openNotes(),
  latestRelease: latestRelease(),
};
status.counts = {
  roadmapOpen: status.roadmap.filter(i => i.state === 'open').length,
  roadmapPartial: status.roadmap.filter(i => i.state === 'partial').length,
  notesNeedingCheck: status.notesNeedingCheck.length,
};
fs.writeFileSync('docs/status.json', JSON.stringify(status, null, 2) + '\n');
console.log(`docs/status.json: ${status.counts.roadmapOpen} open + ${status.counts.roadmapPartial} partial roadmap items, ` +
  `${status.counts.notesNeedingCheck} notes to check, latest release ${status.latestRelease}, version ${version}`);