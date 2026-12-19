import test from 'node:test';
import assert from 'node:assert/strict';
import { createOwnerAuth } from './authorization.mjs';

const audience = 'example.apps.googleusercontent.com';
const emails = ['first.owner@gmail.com', 'second.owner@gmail.com'];

function fixture() {
  let time = 1800000000000;
  let claims;
  const consumed = new Set();
  const auth = createOwnerAuth({
    audience, emails, signingKey: Buffer.alloc(32, 93), now: () => time,
    async verifyGoogle(token, expectedAudience) {
      assert.equal(expectedAudience, audience);
      return token === 'valid-fixture-token' ? claims : null;
    },
    async consumeNonce(id) {
      if (consumed.has(id)) return false;
      consumed.add(id);
      return true;
    }
  });

  function attempt(overrides = {}) {
    const { nonce, clientId } = auth.challenge();
    assert.equal(clientId, audience);
    claims = {
      sub: 'test-google-account', email: emails[0], email_verified: true,
      nonce, exp: Math.floor(time / 1000) + 1300, ...overrides
    };
    return { nonce, idToken: 'valid-fixture-token' };
  }

  return { auth, attempt, advance: ms => { time += ms; } };
}

test('only the two verified Gmail addresses get the bounded session', async () => {
  const { auth, attempt } = fixture();
  assert.deepEqual(await auth.verify(attempt()), { expiresInSeconds: 900 });
  assert.deepEqual(await auth.verify(attempt({ email: emails[1].toUpperCase() })), { expiresInSeconds: 900 });
  assert.equal(await auth.verify(attempt({ email: 'someone.else@gmail.com' })), null);
  assert.equal(await auth.verify(attempt({ email_verified: false })), null);
  assert.equal(await auth.verify(attempt({ email: 'first.owner+alias@gmail.com' })), null);
  assert.equal(await auth.verify(attempt({ email_verified: 'true' })), null);
});

test('a forged Google credential, wrong nonce, or expired challenge cannot grant access', async () => {
  const { auth, attempt, advance } = fixture();
  assert.equal(await auth.verify({ ...attempt(), idToken: 'forged-fixture-token' }), null);
  const wrongNonce = attempt({ nonce: 'unexpected' });
  assert.equal(await auth.verify(wrongNonce), null);
  const tamper = attempt();
  const index = tamper.nonce.indexOf('.') + 1;
  const wrong = tamper.nonce[index] === 'A' ? 'B' : 'A';
  assert.equal(await auth.verify({ ...tamper, nonce: tamper.nonce.slice(0, index) + wrong + tamper.nonce.slice(index + 1) }), null);
  const expired = attempt();
  advance(5 * 60 * 1000);
  assert.equal(await auth.verify(expired), null);
});

test('a challenge grants access once, and only for the remaining Google token lifetime', async () => {
  const { auth, attempt } = fixture();
  const request = attempt({ exp: 1800000120 });
  const results = await Promise.all([auth.verify(request), auth.verify(request)]);
  assert.equal(results.filter(Boolean).length, 1);
  assert.deepEqual(results.find(Boolean), { expiresInSeconds: 120 });
});

test('startup requires two distinct private allowlist entries and a real signing key', () => {
  for (const override of [{emails: [emails[0], emails[0]]}, {signingKey: Buffer.alloc(12)}, {audience: ''}]) {
    assert.throws(() => createOwnerAuth({
      audience, emails, signingKey: Buffer.alloc(32, 93), ...override
    }), /configuration/);
  }
});
