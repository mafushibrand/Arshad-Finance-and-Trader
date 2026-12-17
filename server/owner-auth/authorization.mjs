import { createHmac, randomBytes, timingSafeEqual } from 'node:crypto';

const challengeLifetime = 5 * 60;
const sessionLifetime = 15 * 60;

export function createOwnerAuth({ audience, emails, signingKey, verifyGoogle, consumeNonce, now = () => Date.now() }) {
  const allowlist = new Set(emails.map(value => value.trim().toLowerCase()));
  if (!/^[\w-]+\.apps\.googleusercontent\.com$/.test(audience) ||
      !Buffer.isBuffer(signingKey) || signingKey.length < 32 ||
      allowlist.size !== 2 || [...allowlist].some(email => !/^[a-z0-9.]+@gmail\.com$/.test(email))) {
    throw new Error('Owner authentication configuration is incomplete or invalid');
  }

  function signature(payload) {
    return createHmac('sha256', signingKey).update(payload).digest();
  }

  return {
    challenge() {
      const expiresAt = Math.floor(now() / 1000) + challengeLifetime;
      const payload = expiresAt + '.' + randomBytes(24).toString('base64url');
      return { nonce: payload + '.' + signature(payload).toString('base64url'), clientId: audience };
    },

    async verify({ nonce, idToken }) {
      if (typeof idToken !== 'string' || idToken.length < 10 || idToken.length > 8192 ||
          typeof nonce !== 'string' || !/^\d{10,12}\.[\w-]{32}\.[\w-]{43}$/.test(nonce)) return null;

      const [expiry, random, encodedMac] = nonce.split('.');
      const expiresAt = Number(expiry);
      const mac = Buffer.from(encodedMac, 'base64url');
      if (expiresAt * 1000 <= now() || expiresAt > Math.floor(now() / 1000) + challengeLifetime ||
          mac.length !== 32 || !timingSafeEqual(mac, signature(expiry + '.' + random))) return null;

      const identity = await verifyGoogle(idToken, audience);
      const email = typeof identity?.email === 'string' ? identity.email.toLowerCase() : '';
      const expectedNonce = identity?.nonce === nonce;
      const tokenSecondsRemaining = Number(identity?.exp) - Math.ceil(now() / 1000);
      if (!expectedNonce || !identity.sub || identity.email_verified !== true ||
          !allowlist.has(email) || !Number.isFinite(tokenSecondsRemaining) || tokenSecondsRemaining <= 0 ||
          expiresAt * 1000 <= now()) return null;

      const consumed = await consumeNonce(random, new Date(expiresAt * 1000));
      if (!consumed) return null;
      return { expiresInSeconds: Math.min(tokenSecondsRemaining, sessionLifetime) };
    }
  };
}
