# H6N CS16 License System

This system is isolated to this repository and the `h6n-peek-development` branch. The original `CS16-ANDROID-ALGERIA` repository is not modified.

## Behavior
- Each app installation creates a random UUID. It is not an IMEI, phone number, or hardware serial.
- On each launch, the Android launcher checks the online license service before opening Xash3D.
- New installations are registered as `pending` and cannot launch until approved.
- The owner can approve, block, or reset an installation and optionally assign an expiry.
- First-seen and last-seen timestamps are recorded.
- The check fails closed when the service is unreachable. An internet connection is required at launch.

## Supabase project
- Project: `H6N-CS16-LICENSE`
- Region: `eu-west-1`
- Project ref: `geacvpcvmdldrljtaatm`
- API URL: `https://geacvpcvmdldrljtaatm.supabase.co`
- Only the publishable key is embedded in Android. Never place the service-role/secret key in Android or GitHub.
- Both database tables have RLS enabled and direct client access revoked. Edge Functions use the server-side service key.

## Live services
- License check: `https://geacvpcvmdldrljtaatm.supabase.co/functions/v1/cs16-license-check`
- Owner panel: `https://geacvpcvmdldrljtaatm.supabase.co/functions/v1/cs16-license-panel`
- Admin API: `cs16-license-admin`, requires a valid Supabase Auth user JWT and `app_metadata.role = admin`.

## Owner setup
1. Create an owner user in Supabase Dashboard > Authentication > Users.
2. In Supabase SQL Editor, assign the admin role (replace the email):
   `update auth.users set raw_app_meta_data = coalesce(raw_app_meta_data, '{}'::jsonb) || '{"role":"admin"}'::jsonb where email = 'OWNER_EMAIL';`
3. Sign in to the owner panel using that email and password.
4. New app installations appear as pending. Select Approve or Block beside a device.

## Limitations
- The UUID identifies an app installation, not a person or an immutable physical device. Reinstalling can create a new ID; therefore the dashboard counts installations, not verified people.
- Online verification is required at every launch; network or service outages block launching.
- This is license enforcement, not tamper-proof DRM. A modified APK could bypass a client-side check.
- Inform users that the app records an app-generated installation ID, device model label, and license-check timestamps.
