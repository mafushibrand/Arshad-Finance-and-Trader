import { createServer } from 'node:http';
import { Firestore } from '@google-cloud/firestore';
import { OAuth2Client } from 'google-auth-library';
import { createOwnerAuth } from './authorization.mjs';

const google = new OAuth2Client();
const db = new Firestore();
const key = process.env.OWNER_CHALLENGE_SECRET ?? '';
if (!/^[a-f0-9]{64}$/i.test(key)) throw new Error('An owner challenge secret is required');

const auth = createOwnerAuth({
  audience: process.env.GOOGLE_WEB_CLIENT_ID ?? '',
  emails: (process.env.OWNER_EMAIL_ALLOWLIST ?? '').split(','),
  signingKey: Buffer.from(key, 'hex'),
  async verifyGoogle(idToken, audience) {
    try {
      return (await google.verifyIdToken({ idToken, audience })).getPayload();
    } catch {
      return null;
    }
  },
  async consumeNonce(id, expiresAt) {
    try {
      await db.collection('ownerAuthNonce').doc(id).create({ expiresAt });
      return true;
    } catch (error) {
      if (error.code === 6) return false; // Firestore ALREADY_EXISTS
      throw error;
    }
  }
});

function send(response, status, body) {
  response.writeHead(status, {
    'content-type': 'application/json; charset=utf-8',
    'cache-control': 'no-store'
  });
  response.end(JSON.stringify(body));
}

createServer(async (request, response) => {
  try {
    if (request.method !== 'POST') return send(response, 405, { error: 'method_not_allowed' });
    if (request.url === '/developer/challenge') return send(response, 200, auth.challenge());
    if (request.url !== '/developer/verify') return send(response, 404, { error: 'not_found' });
    if (!/^application\/json(?:;|$)/i.test(request.headers['content-type'] ?? '')) {
      return send(response, 415, { error: 'invalid_content_type' });
    }
    const chunks = [];
    let size = 0;
    for await (const chunk of request) {
      size += chunk.length;
      if (size > 10000) return send(response, 413, { error: 'request_too_large' });
      chunks.push(chunk);
    }
    let requestBody;
    try {
      requestBody = JSON.parse(Buffer.concat(chunks).toString('utf8'));
    } catch {
      return send(response, 400, { error: 'invalid_json' });
    }
    const result = requestBody && typeof requestBody === 'object' && await auth.verify(requestBody);
    return result ? send(response, 200, result) : send(response, 403, { error: 'verification_denied' });
  } catch {
    return send(response, 503, { error: 'verification_unavailable' });
  }
}).listen(Number(process.env.PORT ?? 8080), '0.0.0.0');
