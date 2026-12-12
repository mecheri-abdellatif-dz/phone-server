'use strict';
// Guards the OmniRoute routing-mode controls: the saved radio must be restored and Only must hide
// every manual routing control, while First keeps the chain and fallback available.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const html = fs.readFileSync(path.join(__dirname, '..', 'app/src/main/assets/dashboard.html'), 'utf8');

test('every routing mode has a radio and restores its own saved id', () => {
  for (const [mode, id] of Object.entries({
    MANUAL: 'rmManual',
    OMNIROUTE_ONLY: 'rmOmniOnly',
    OMNIROUTE_FIRST: 'rmOmniFirst',
  })) {
    assert.match(html, new RegExp(`name="routingMode" value="${mode}" id="${id}"`));
    assert.match(html, new RegExp(`${mode}: '${id}'`));
  }
  assert.match(html, /document\.getElementById\(ids\[mode\] \|\| ids\.MANUAL\)/);
});

test('Only hides the manual chain and fallback; First keeps both', () => {
  const fn = html.match(/function toggleChainEditor\(mode\) \{[\s\S]*?\n\}/);
  assert.ok(fn, 'toggleChainEditor exists');
  assert.match(fn[0], /mode === 'MANUAL' \|\| mode === 'OMNIROUTE_FIRST'/);
  assert.match(fn[0], /chainEditor\.style\.display = manualRouting/);
  assert.match(fn[0], /fallbackLabel\.style\.display = manualRouting/);
});

test('routing-mode changes are saved through the AI settings endpoint', () => {
  assert.match(html, /body: \{routingMode: mode\}/);
  assert.match(html, /initRoutingMode\(s\)/);
});
