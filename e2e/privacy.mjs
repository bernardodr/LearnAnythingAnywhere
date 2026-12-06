// The privacy page (issue #16) in the real web app: open to anyone at /privacy, reached from the title page, the
// sign-up form and Settings, and back again; says who runs LAA and how to reach them, and names no AI company (the
// owner's choice). Run it with `./e2e/run.sh privacy [screenshot dir]` (a scratch database in practice mode, no AI keys).
// Exits non-zero on any failure.
import assert from 'node:assert/strict';

import { connect } from './lib/cdp.mjs';

const APP = process.env.APP ?? 'http://localhost:8099/';
const OUT = process.argv[2];
const EMAIL = `privacy-${Date.now()}@laa.dev`;
const ok = (s) => console.log('✓ ' + s);

const b = await connect({ outDir: OUT });
const { send, evaluate, hasText, waitFor, click, problems, shot, sleep } = b;
const onPrivacy = `!![...document.querySelectorAll('[role="heading"]')].find((h) => h.textContent === 'Privacy')`;
const onTitlePage = `!!document.querySelector('[aria-label="Sign in"]')`;
const text = () => evaluate('document.body.innerText');

try {
  await send('Storage.clearDataForOrigin', { origin: new URL(APP).origin, storageTypes: 'all' });

  // Signed out, from the title page.
  await send('Page.navigate', { url: APP });
  await waitFor('title page', onTitlePage, 20000);
  await click('Privacy');
  await waitFor('the privacy page', onPrivacy);
  assert.equal(new URL(await evaluate('location.href')).pathname, '/privacy', 'at /privacy');
  const page = await text();
  for (const words of ['Last updated', 'LAA is run by Dan, in London, in the UK', 'What we keep', 'Why we use it',
    'The AI services that write your lessons', 'Who else handles it', 'Outside the UK', 'How long we keep it',
    'On your device', 'Your rights', 'Keeping it safe', 'Changes to this page', 'ico.org.uk/make-a-complaint']) {
    assert.ok(page.includes(words), `the page says "${words}"`);
  }
  assert.ok(!/OpenAI|Anthropic|Claude|Gemini|Google|ChatGPT/.test(page), 'no AI company is named');
  const support = await evaluate(`[...document.querySelectorAll('[role="link"]')].filter((e) => e.textContent === 'support@learnanythinganywhere.app').length`);
  assert.ok(support >= 2, 'the support address is a link where people are told to write');
  await shot('privacy');
  await click('Back');
  await waitFor('back on the title page', onTitlePage);
  ok('from the title page: the privacy page at /privacy, every part there, the support address, no AI company named; and back');

  // Straight to its address, with nowhere to go back to.
  await send('Page.navigate', { url: new URL('privacy', APP).href });
  await waitFor('the privacy page, opened by its address', onPrivacy, 20000);
  await click('Back');
  await waitFor('the title page', onTitlePage);
  ok('opened straight from its address, signed out; Back goes to the title page');

  // The sign-up form says where to read it.
  await click('New here? Create an account');
  await waitFor('the sign-up form', hasText('Create your account'));
  await evaluate(`[...document.querySelectorAll('[role="link"]')].find((e) => e.textContent === 'Privacy').click()`);
  await waitFor('the privacy page, from sign-up', onPrivacy);
  await click('Back');
  await waitFor('the sign-up form again', hasText('Create your account'));
  ok('the sign-up form links to it');

  // Signed in, from Settings.
  await click('Have an account? Sign in');
  await click('Developer sign-in');
  await b.type('Email', EMAIL);
  await click('Sign in without a password');
  await waitFor('the library', hasText('Your library'));
  await click('Settings and account');
  await waitFor('settings', hasText('How your textbooks are written'));
  await click('Privacy');
  await waitFor('the privacy page, from settings', onPrivacy);
  await sleep(300);
  await click('Back');
  await waitFor('settings again', hasText('How your textbooks are written'));
  ok('Settings links to it, and Back returns there');

  assert.deepEqual(problems, [], 'no console errors or warnings');
  ok('no console errors or warnings');
} catch (e) {
  console.error('✗ ' + (e.stack ?? e));
  await shot('FAILED');
  process.exitCode = 1;
} finally {
  b.ws.close();
}
