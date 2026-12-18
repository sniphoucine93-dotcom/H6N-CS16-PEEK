package su.xash.cs16client;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class LicenseGate {
    private static final String API_URL = "https://geacvpcvmdldrljtaatm.supabase.co/functions/v1/cs16-license-check";
    private static final String PUBLIC_KEY = "sb_publishable_ztSB8Btf1S3NQQwE_Lfldw_9er4GY5V";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private LicenseGate() {}

    static void launch(Activity activity, String gameDir) {
        activity.setContentView(android.R.layout.simple_list_item_1);
        EXECUTOR.execute(() -> {
            boolean allowed = false;
            String message = "Could not contact the license server. Connect to the internet and try again.";
            try {
                SharedPreferences prefs = activity.getSharedPreferences("h6n_license", Activity.MODE_PRIVATE);
                String deviceId = prefs.getString("device_id", null);
                if (deviceId == null) {
                    deviceId = UUID.randomUUID().toString();
                    prefs.edit().putString("device_id", deviceId).apply();
                }

                JSONObject body = new JSONObject();
                body.put("app_id", "cs16-android");
                body.put("device_id", deviceId);
                body.put("device_label", Build.MANUFACTURER + " " + Build.MODEL);

                HttpURLConnection connection = (HttpURLConnection) new URL(API_URL).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setRequestProperty("apikey", PUBLIC_KEY);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes("UTF-8"));
                }

                int statusCode = connection.getResponseCode();
                InputStream stream = statusCode >= 200 && statusCode < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder response = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream))) {
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                }
                connection.disconnect();

                JSONObject result = new JSONObject(response.toString());
                allowed = result.optBoolean("allowed", false);
                message = result.optString("message", message);
            } catch (Exception ignored) {
                // Fail closed: no game launch without a fresh successful license check.
            }

            final boolean canLaunch = allowed;
            final String statusMessage = message;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (canLaunch) {
                    openGame(activity, gameDir);
                } else {
                    new AlertDialog.Builder(activity)
                            .setTitle("H6N CS16 License")
                            .setMessage(statusMessage + "\n\nDevice ID: " +
                                    activity.getSharedPreferences("h6n_license", Activity.MODE_PRIVATE)
                                            .getString("device_id", "unknown"))
                            .setCancelable(false)
                            .setPositiveButton("Retry", (dialog, which) -> launch(activity, gameDir))
                            .setNegativeButton("Close", (dialog, which) -> activity.finish())
                            .show();
                }
            });
        });
    }

    private static void openGame(Activity activity, String gameDir) {
        String pkg = "su.xash.engine.test";
        try {
            activity.getPackageManager().getPackageInfo(pkg, 0);
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            try {
                pkg = "su.xash.engine";
                activity.getPackageManager().getPackageInfo(pkg, 0);
            } catch (android.content.pm.PackageManager.NameNotFoundException ex) {
                activity.startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/FWGS/xash3d-fwgs/releases/tag/continuous"))
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                activity.finish();
                return;
            }
        }

        activity.startActivity(new Intent().setComponent(
                new android.content.ComponentName(pkg, "su.xash.engine.XashActivity"))
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra("gamedir", gameDir)
                .putExtra("gamelibdir", activity.getApplicationInfo().nativeLibraryDir)
                .putExtra("argv", "-dev 2 -log -dll @yapb")
                .putExtra("package", activity.getPackageName()));
        activity.finish();
    }
}