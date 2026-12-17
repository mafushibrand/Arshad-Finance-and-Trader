# Developer Google verification

The Android app uses Credential Manager and obtains a Google ID token for the Web OAuth client belonging to Arshad Finance. This service verifies the token with Google's Node library, checks a verified Gmail address against exactly two server-configured accounts, and consumes the challenge atomically in Firestore. The app keeps the resulting allowance in memory for up to 15 minutes. It does not take an email typed into a local profile, a PIN, an installation identifier, or a payment document as developer authorization.

## Configure Google Cloud

1. Create or select the user-owned project, configure its OAuth consent screen, and add both designated Gmail accounts as test users while the consent screen is in testing.
2. Create a Web OAuth client and an Android OAuth client in that project. The Android client uses the app package `com.aistudio.arshadfinance.v2stock.standalone5` and SHA-1 from the actual APK signing certificate. The Web client ID goes in `GOOGLE_WEB_CLIENT_ID`.
3. Create a Firestore Native database. Give the Cloud Run service account `roles/datastore.user`. Set a Firestore TTL policy for the `ownerAuthNonce` collection group on the `expiresAt` field.
4. Supply three runtime settings to the service. Set `GOOGLE_WEB_CLIENT_ID` to the public Web client ID. Set `OWNER_EMAIL_ALLOWLIST` to the comma-separated pair approved by the owner. Set `OWNER_CHALLENGE_SECRET` from Secret Manager using a securely generated 32-byte key represented as 64 hexadecimal characters. Keep the allowlist in private deployment configuration. There is no OAuth client secret in the APK.
5. Build and deploy this directory as a Cloud Run container. Allow access to its HTTPS endpoints from the Android app so applicants can present Google credentials. The service checks every developer sign-in. It never logs tokens or account details. Apply request quotas at the project boundary if the service will be publicly distributed.

Set `ownerAuthUrl` to the service's HTTPS origin, for example using `-PownerAuthUrl=https://owner-auth.example.com` when building the Android app. With no configured origin, Developer sign-in stays disabled. Use the existing APK signer and verify that the release can update the current installation before distributing it.

On a phone, test both allowlisted accounts and a separate unlisted Google account using the signed release. Verify that developer access ends on sign-out, process restart, and expiry. Test the public profile and signed business activation as independent flows.

The server verifies developer identity only. Catalog, ledger and owner tools in the APK are local, and a modified application or rooted device is outside local enforcement. Any future server-side business data or payment operation must enforce authorization on its own server. Payment confirmation continues to use the existing signed activation process; this service never marks an invoice or purchase as paid.

Run the verifier's policy tests with `npm test`. These tests use injected Google and Firestore adapters. They do not exercise a live OAuth project.
