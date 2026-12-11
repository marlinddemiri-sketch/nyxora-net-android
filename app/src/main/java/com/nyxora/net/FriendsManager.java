package com.nyxora.net;

import android.app.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.os.Build;
import java.security.SecureRandom;

public class FriendsManager {

    private static final int BG = Color.rgb(8, 11, 20);
    private static final int PANEL = Color.rgb(21, 28, 44);
    private static final int PURPLE = Color.rgb(164, 130, 255);
    private static final int MUTED = Color.rgb(145, 157, 181);

    private static String inviteCode;

    private static GradientDrawable shape(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(22);
        d.setStroke(1, Color.rgb(42, 51, 72));
        return d;
    }

    private static TextView text(Activity a, String value,
                                 int size, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private static String makeCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            if (i == 4) code.append("-");
            code.append(chars.charAt(random.nextInt(chars.length())));
        }
        return code.toString();
    }

    public static void show(Activity a) {
        if (inviteCode == null) inviteCode = makeCode();

        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22, 24, 22, 24);
        scroll.addView(root);

        TextView title = text(a, "NYXORA FRIENDS", 23,
                             Color.WHITE, true);
        root.addView(title);

        TextView subtitle = text(a,
            "Connect with friends and share device information.",
            13, MUTED, false);
        LinearLayout.LayoutParams sp =
            new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = 8;
        root.addView(subtitle, sp);

        TextView deviceTitle = text(a, "YOUR DEVICE", 13,
                                    MUTED, true);
        LinearLayout.LayoutParams tp =
            new LinearLayout.LayoutParams(-1, -2);
        tp.topMargin = 28;
        root.addView(deviceTitle, tp);

        LinearLayout device = new LinearLayout(a);
        device.setOrientation(LinearLayout.VERTICAL);
        device.setPadding(16, 16, 16, 16);
        device.setBackground(shape(PANEL));
        root.addView(device);

        addLine(a, device, "Manufacturer", Build.MANUFACTURER);
        addLine(a, device, "Model", Build.MODEL);
        addLine(a, device, "Android", Build.VERSION.RELEASE);

        TextView inviteTitle = text(a, "INVITE CODE", 13,
                                    MUTED, true);
        LinearLayout.LayoutParams ip =
            new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = 26;
        root.addView(inviteTitle, ip);

        TextView code = text(a, inviteCode, 27,
                             PURPLE, true);
        code.setGravity(Gravity.CENTER);
        code.setPadding(10, 22, 10, 22);
        code.setBackground(shape(PANEL));
        root.addView(code);

        Button share = new Button(a);
        share.setText("SHARE INVITE CODE");
        root.addView(share);

        share.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT,
                "Add me on NYXORA NET. My invite code is "
                + inviteCode);
            a.startActivity(Intent.createChooser(
                intent, "Share NYXORA invite"));
        });

        TextView status = text(a,
            "ONLINE SYNC NOT CONFIGURED",
            13, Color.rgb(255, 190, 90), true);
        LinearLayout.LayoutParams statusParams =
            new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = 24;
        root.addView(status, statusParams);

        TextView note = text(a,
            "This is the friends interface foundation. "
            + "Invite codes are currently generated on this phone "
            + "only. Online invitations and friend syncing require "
            + "a configured backend.",
            12, MUTED, false);
        LinearLayout.LayoutParams np =
            new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = 10;
        root.addView(note, np);

        new AlertDialog.Builder(a)
            .setView(scroll)
            .setPositiveButton("CLOSE", null)
            .show();
    }

    private static void addLine(Activity a, LinearLayout parent,
                                String label, String value) {
        TextView t = text(a, label + "\n" + value,
                          14, Color.WHITE, false);
        t.setPadding(0, 8, 0, 8);
        parent.addView(t);
    }
}
