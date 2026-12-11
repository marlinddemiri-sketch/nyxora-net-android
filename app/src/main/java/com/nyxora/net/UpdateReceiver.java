package com.nyxora.net;

import android.content.*;
import android.app.*;
import android.content.pm.PackageInstaller;
import android.widget.Toast;
import android.os.Build;

public class UpdateReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE);

        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(confirm);
            }
        } else if (status == PackageInstaller.STATUS_SUCCESS) {
            String updated = intent.getStringExtra("asset_updated");

            if (updated != null) {
                context.getSharedPreferences("nyxora_updates", 0)
                    .edit().putString("installed_asset", updated).apply();
            }

            Toast.makeText(context,
                "NYXORA NET updated successfully!",
                Toast.LENGTH_LONG).show();

        } else {
            String message = intent.getStringExtra(
                PackageInstaller.EXTRA_STATUS_MESSAGE);

            Toast.makeText(context,
                "Update failed: " + message,
                Toast.LENGTH_LONG).show();
        }
    }
}
