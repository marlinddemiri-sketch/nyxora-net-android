package com.nyxora.net;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.widget.TextView;
import android.content.pm.PackageInstaller;
import org.json.*;
import java.io.*;
import java.net.*;

public class UpdateManager {

    private static TextView statusView;
    private static String currentStatus = "AUTO UPDATE • Checking...";

    public static void attachStatus(TextView view) {
        statusView = view;
        view.setText(currentStatus);
    }

    private static void setStatus(String status) {
        currentStatus = status;
        if (statusView != null) {
            statusView.post(() -> statusView.setText(status));
        }
    }

    private static final String API =
        "https://api.github.com/repos/marlinddemiri-sketch/nyxora-net-android/releases/tags/latest";

    public static void check(Activity activity) {
        setStatus("AUTO UPDATE • Checking...");
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection)
                    new URL(API).openConnection();
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setConnectTimeout(10000);
                c.setReadTimeout(15000);

                JSONObject release = new JSONObject(
                    new String(c.getInputStream().readAllBytes())
                );
                c.disconnect();

                JSONArray assets = release.getJSONArray("assets");
                String download = null;
                String updated = null;

                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.getJSONObject(i);
                    if (asset.getString("name").equals("app-debug.apk")) {
                        download = asset.getString("browser_download_url");
                        updated = asset.getString("updated_at");
                        break;
                    }
                }

                if (download == null) {
                    setStatus("AUTO UPDATE • No release found");
                    return;
                }

                SharedPreferences prefs =
                    activity.getSharedPreferences("nyxora_updates", 0);

                if (updated.equals(prefs.getString("installed_asset", ""))) {
                    setStatus("AUTO UPDATE • App is up to date");
                    return;
                }

                setStatus("AUTO UPDATE • Update available");

                String finalDownload = download;
                String finalUpdated = updated;

                new Handler(Looper.getMainLooper()).post(() -> {
                    if (activity.isFinishing()) return;

                    new AlertDialog.Builder(activity)
                        .setTitle("NYXORA NET update available")
                        .setMessage("A newer version is available. Update now?")
                        .setNegativeButton("Later", null)
                        .setPositiveButton("UPDATE", (d, w) ->
                            downloadAndInstall(activity, finalDownload, finalUpdated))
                        .show();
                });

            } catch (Exception e) {
                android.util.Log.e("NYXORA_UPDATE", "Update check failed", e);
            }
        }).start();
    }

    private static void downloadAndInstall(
        Activity a, String url, String updated) {

        setStatus("AUTO UPDATE • Downloading...");

        new Thread(() -> {
            try {
                if (Build.VERSION.SDK_INT >= 26 &&
                    !a.getPackageManager().canRequestPackageInstalls()) {

                    Intent settings = new Intent(
                        android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + a.getPackageName())
                    );
                    a.startActivity(settings);
                    return;
                }

                HttpURLConnection c = (HttpURLConnection)
                    new URL(url).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);

                File apk = new File(a.getCacheDir(), "nyxora-update.apk");

                try (InputStream in = c.getInputStream();
                     FileOutputStream out = new FileOutputStream(apk)) {
                    byte[] buffer = new byte[8192];
                    int n;
                    while ((n = in.read(buffer)) != -1)
                        out.write(buffer, 0, n);
                }
                c.disconnect();

                PackageInstaller installer =
                    a.getPackageManager().getPackageInstaller();

                PackageInstaller.SessionParams params =
                    new PackageInstaller.SessionParams(
                        PackageInstaller.SessionParams.MODE_FULL_INSTALL);

                params.setAppPackageName("com.nyxora.net");

                int id = installer.createSession(params);
                PackageInstaller.Session session =
                    installer.openSession(id);

                try (InputStream in = new FileInputStream(apk);
                     OutputStream out = session.openWrite("base.apk", 0, -1)) {

                    byte[] buffer = new byte[8192];
                    int n;
                    while ((n = in.read(buffer)) != -1)
                        out.write(buffer, 0, n);

                    session.fsync(out);
                }

                Intent callback = new Intent(a, UpdateReceiver.class);
                callback.putExtra("asset_updated", updated);

                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 31)
                    flags |= PendingIntent.FLAG_MUTABLE;

                PendingIntent pending = PendingIntent.getBroadcast(
                    a, id, callback, flags);

                setStatus("AUTO UPDATE • Waiting for approval");
                session.commit(pending.getIntentSender());

            } catch (Exception e) {
                android.util.Log.e("NYXORA_UPDATE", "Installation failed", e);
                new Handler(Looper.getMainLooper()).post(() ->
                    android.widget.Toast.makeText(
                        a, "Update failed: " + e.getMessage(),
                        android.widget.Toast.LENGTH_LONG).show());
            }
        }).start();
    }
}
