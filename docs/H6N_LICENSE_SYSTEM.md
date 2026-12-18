# H6N CS16 License System

This system is isolated to this repository and the `h6n-peek-development` branch.

## Behavior
- Each installation creates a random app-scoped UUID. It is not an IMEI, phone number, or hardware serial.
- On each launch, the Android launcher checks the online license service before opening Xash3D.
- First-seen installations are registered as `pending` and cannot launch until approved.
- The owner can set a device to `active`, `blocked`, or `pending`, and optionally set an expiry.
- The service records first-seen and last-seen timestamps. A dashboard can count unique installations and recent activity.
- The check fails closed when the service is unreachable. This means an internet connection is required at launch.

## Supabase project
- Project: `H6N-CS16-LICENSE`
- Region: `eu-west-1`
- Project ref: `geacvpcvmdldrljtaatm`
- Public API URL: `https://geacvpcvmdldrljtaatm.supabase.co`
- Only the publishable key is embedded in the Android client. Never place the service-role/secret key in Android or GitHub.
- Database tables have RLS enabled and direct client access revoked. Edge Functions use the server-side service key.

## Functions
- `cs16-license-check`: public app check; registers unknown installations as pending and returns allow/deny.
- `cs16-license-admin`: requires a Supabase Auth access token and `app_metadata.role = admin`; supports listing devices and changing a license status.

## Admin bootstrap
1. Create an owner account in Supabase Auth.
2. In the Supabase SQL editor, set that account's app metadata role to admin (replace the email):
   `update auth.users set raw_app_meta_data = coalesce(raw_app_meta_data, '{}'::jsonb) || '{"role":"admin"}'::jsonb where email = 'OWNER_EMAIL';`
3. Sign in to the future H6N License dashboard using that account.

## Limitations
- The device UUID identifies an app installation, not a person or an immutable physical device. Reinstalling the app can create a new ID.
- Online verification is needed on every launch; service/network outages block launching.
- This is license enforcement, not tamper-proof DRM. A modified APK may bypass client-side checks; server-side protected services are needed for stronger enforcement.
- Users should be informed that the app records an app-generated installation ID, device model label, and license-check timestamps.
