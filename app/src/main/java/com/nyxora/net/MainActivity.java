package com.nyxora.net;

import android.app.*;
import android.os.*;
import android.net.*;
import android.content.*;
import android.app.ActivityManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.net.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {

    private final Handler handler = new Handler();
    private LinearLayout root;
    private TextView status, download, upload, ping, connection;
    private TextView cpu, ram, ip, dns, interfaces, received, sent;
    private TextView deviceModel, deviceAndroid, deviceBrand;
    private long oldRx = -1, oldTx = -1, lastTime = 0;
    private boolean running = true;
    private long previousCpuTotal = 0, previousCpuIdle = 0;

    private int bg = Color.rgb(8, 11, 20);
    private int panel = Color.rgb(21, 28, 44);
    private int purple = Color.rgb(164, 130, 255);
    private int blue = Color.rgb(75, 215, 255);
    private int green = Color.rgb(70, 225, 175);

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildUI();
        update();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        d.setStroke(1, Color.rgb(42, 51, 72));
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private void space(LinearLayout parent, int height) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(1, height));
    }

    private void section(String title) {
        TextView t = text(title, 13, Color.rgb(143, 155, 181), true);
        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = 25;
        p.bottomMargin = 12;
        root.addView(t, p);
    }

    private LinearLayout card() {
        LinearLayout c = column();
        c.setPadding(16, 16, 16, 16);
        c.setBackground(shape(panel, 22));
        return c;
    }

    private TextView metric(LinearLayout parent, String label,
                            String initial, int color) {
        TextView title = text(label, 11,
            Color.rgb(145, 157, 181), true);
        parent.addView(title);

        TextView value = text(initial, 27, color, true);
        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = 10;
        parent.addView(value, p);
        return value;
    }

    private void buildUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(bg);

        root = column();
        root.setPadding(20, 20, 20, 25);
        scroll.addView(root);
        setContentView(scroll);

        LinearLayout heading = row();
        TextView logo = text("NYXORA ", 24, Color.WHITE, true);
        TextView net = text("NET", 24, purple, true);
        heading.addView(logo);
        heading.addView(net);
        root.addView(heading);

        status = text("● CONNECTING", 12, green, true);
        LinearLayout.LayoutParams sp =
            new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = 8;
        root.addView(status, sp);

        Button friendsButton = new Button(this);
        friendsButton.setText("FRIENDS");
        friendsButton.setOnClickListener(v -> FriendsManager.show(this));
        LinearLayout.LayoutParams friendsParams =
            new LinearLayout.LayoutParams(-1, -2);
        friendsParams.topMargin = 18;
        root.addView(friendsButton, friendsParams);

        TextView updateStatus = new TextView(this);
        updateStatus.setText("AUTO UPDATE • Starting...");
        updateStatus.setTextSize(12);
        updateStatus.setTextColor(Color.LTGRAY);
        updateStatus.setPadding(16, 12, 16, 12);
        updateStatus.setBackgroundColor(Color.rgb(21, 28, 44));
        root.addView(updateStatus,
            new LinearLayout.LayoutParams(-1, -2));
        UpdateManager.attachStatus(updateStatus);

        section("NETWORK OVERVIEW");

        LinearLayout grid1 = row();
        root.addView(grid1);
        LinearLayout c1 = card();
        LinearLayout c2 = card();
        LinearLayout.LayoutParams half =
            new LinearLayout.LayoutParams(0, -2, 1);
        half.rightMargin = 6;
        grid1.addView(c1, half);
        LinearLayout.LayoutParams half2 =
            new LinearLayout.LayoutParams(0, -2, 1);
        half2.leftMargin = 6;
        grid1.addView(c2, half2);

        download = metric(c1, "DOWNLOAD", "0.00", blue);
        TextView dm = text("Mbps", 11, purple, false);
        c1.addView(dm);

        upload = metric(c2, "UPLOAD", "0.00", purple);
        c2.addView(text("Mbps", 11, purple, false));

        space(root, 12);

        LinearLayout grid2 = row();
        root.addView(grid2);
        LinearLayout c3 = card();
        LinearLayout c4 = card();
        grid2.addView(c3, half);
        grid2.addView(c4, half2);

        ping = metric(c3, "LATENCY", "--", green);
        c3.addView(text("Milliseconds", 11, purple, false));

        connection = metric(c4, "CONNECTION", "--", green);
        c4.addView(text("Network status", 11, purple, false));

        section("DEVICE MONITOR");

        LinearLayout grid3 = row();
        root.addView(grid3);
        LinearLayout c5 = card();
        LinearLayout c6 = card();
        grid3.addView(c5, half);
        grid3.addView(c6, half2);

        cpu = metric(c5, "CPU USAGE", "--", blue);
        ram = metric(c6, "RAM USAGE", "--", purple);

        section("DEVICE INFORMATION");
        LinearLayout device = card();
        root.addView(device);
        deviceBrand = addInfo(device, "MANUFACTURER");
        deviceModel = addInfo(device, "PHONE MODEL");
        deviceAndroid = addInfo(device, "ANDROID VERSION");

        deviceBrand.setText(Build.MANUFACTURER);
        deviceModel.setText(Build.MODEL);
        deviceAndroid.setText("Android " + Build.VERSION.RELEASE);

        section("NETWORK INFORMATION");
        LinearLayout info = card();
        root.addView(info);

        ip = addInfo(info, "LOCAL IP");
        dns = addInfo(info, "DNS SERVERS");
        received = addInfo(info, "TOTAL RECEIVED");
        sent = addInfo(info, "TOTAL SENT");

        section("NETWORK INTERFACES");
        LinearLayout network = card();
        root.addView(network);
        interfaces = text("Loading...", 13, Color.WHITE, false);
        network.addView(interfaces);

        section("ABOUT");
        LinearLayout about = card();
        root.addView(about);
        about.addView(text("NYXORA NET", 17, purple, true));
        space(about, 8);
        about.addView(text("Native Android Network Monitor", 12,
            Color.LTGRAY, false));
        space(about, 8);
        about.addView(text("Version 1.0", 11,
            Color.GRAY, false));
    }

    private TextView addInfo(LinearLayout parent, String label) {
        LinearLayout line = row();
        TextView left = text(label, 11,
            Color.rgb(145, 157, 181), false);
        TextView right = text("--", 12, Color.WHITE, true);
        right.setGravity(Gravity.RIGHT);
        line.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        line.addView(right);
        parent.addView(line);
        space(parent, 15);
        return right;
    }

    private String getIP() {
        try {
            Enumeration<NetworkInterface> all =
                NetworkInterface.getNetworkInterfaces();
            while (all.hasMoreElements()) {
                NetworkInterface n = all.nextElement();
                if (!n.isUp() || n.isLoopback()) continue;
                Enumeration<InetAddress> addresses = n.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress a = addresses.nextElement();
                    if (a instanceof Inet4Address &&
                        !a.isLoopbackAddress()) {
                        return a.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}
        return "Unavailable";
    }

    private String getDNS() {
        try {
            ConnectivityManager cm =
                (ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            if (n == null) return "Unavailable";
            LinkProperties lp = cm.getLinkProperties(n);
            if (lp == null) return "Unavailable";
            StringBuilder result = new StringBuilder();
            for (InetAddress a : lp.getDnsServers()) {
                if (result.length() > 0) result.append(", ");
                result.append(a.getHostAddress());
            }
            return result.length() == 0 ? "Unavailable" : result.toString();
        } catch (Exception e) {
            return "Unavailable";
        }
    }

    private String getConnection() {
        ConnectivityManager cm =
            (ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        Network n = cm.getActiveNetwork();
        if (n == null) return "OFFLINE";
        NetworkCapabilities caps = cm.getNetworkCapabilities(n);
        if (caps == null) return "UNKNOWN";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
            return "WI-FI";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
            return "MOBILE";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
            return "ETHERNET";
        return "CONNECTED";
    }

    private double getCpuUsage() {
        try {
            BufferedReader reader = new BufferedReader(
                new FileReader("/proc/stat"));
            String line = reader.readLine();
            reader.close();
            String[] parts = line.trim().split("\\s+");
            long total = 0;
            for (int i = 1; i < parts.length; i++)
                total += Long.parseLong(parts[i]);
            long idle = Long.parseLong(parts[4]);
            double usage = 0;
            if (previousCpuTotal > 0 && total > previousCpuTotal) {
                long diffTotal = total - previousCpuTotal;
                long diffIdle = idle - previousCpuIdle;
                usage = 100.0 * (diffTotal - diffIdle) / diffTotal;
            }
            previousCpuTotal = total;
            previousCpuIdle = idle;
            return Math.max(0, Math.min(100, usage));
        } catch (Exception e) {
            return -1;
        }
    }

    private String latency() {
        try {
            long start = System.nanoTime();
            Socket s = new Socket();
            s.connect(new InetSocketAddress("1.1.1.1", 443), 1800);
            s.close();
            return String.valueOf(
                (System.nanoTime() - start) / 1000000) + " ms";
        } catch (Exception e) {
            return "--";
        }
    }

    private void update() {
        if (!running) return;

        new Thread(() -> {
            String result = latency();
            String localIP = getIP();
            String dnsValue = getDNS();
            String connectionValue = getConnection();

            long rx = android.net.TrafficStats.getTotalRxBytes();
            long tx = android.net.TrafficStats.getTotalTxBytes();
            long now = System.currentTimeMillis();

            double down = 0;
            double up = 0;

            if (oldRx >= 0 && lastTime > 0 && rx >= oldRx && tx >= oldTx) {
                double seconds = Math.max(0.01,
                    (now - lastTime) / 1000.0);
                down = (rx - oldRx) * 8.0 / seconds / 1000000.0;
                up = (tx - oldTx) * 8.0 / seconds / 1000000.0;
            }

            oldRx = rx;
            oldTx = tx;
            lastTime = now;

            double cpuValue = getCpuUsage();
            ActivityManager.MemoryInfo memory =
                new ActivityManager.MemoryInfo();
            ((ActivityManager)getSystemService(ACTIVITY_SERVICE))
                .getMemoryInfo(memory);

            double ramValue = 100.0 *
                (memory.totalMem - memory.availMem) / memory.totalMem;

            ArrayList<String> names = new ArrayList<>();
            try {
                Enumeration<NetworkInterface> all =
                    NetworkInterface.getNetworkInterfaces();
                while (all.hasMoreElements()) {
                    NetworkInterface ni = all.nextElement();
                    if (!ni.isUp()) continue;
                    names.add(ni.getName());
                }
            } catch (Exception ignored) {}

            final double d = down;
            final double u = up;
            final double m = ramValue;
            final String p = result;
            final String address = localIP;
            final String dnsText = dnsValue;
            final String network = connectionValue;
            final String list = names.isEmpty()
                ? "No active interfaces" : android.text.TextUtils.join(", ", names);

            runOnUiThread(() -> {
                download.setText(String.format(Locale.US, "%.2f", d));
                upload.setText(String.format(Locale.US, "%.2f", u));
                ping.setText(p);
                connection.setText(network);
                ip.setText(address);
                dns.setText(dnsText);
                received.setText(formatBytes(rx));
                sent.setText(formatBytes(tx));
                interfaces.setText(list);
                cpu.setText(cpuValue < 0 ? "--" : String.format(Locale.US, "%.1f%%", cpuValue));
                ram.setText(String.format(Locale.US, "%.1f%%", m));
                status.setText(network.equals("OFFLINE")
                    ? "● OFFLINE" : "● CONNECTED");
                status.setTextColor(network.equals("OFFLINE")
                    ? Color.RED : green);
            });
        }).start();

        handler.postDelayed(this::update, 2000);
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1048576)
            return String.format(Locale.US, "%.2f KB", bytes / 1024.0);
        if (bytes < 1073741824)
            return String.format(Locale.US, "%.2f MB",
                bytes / 1048576.0);
        return String.format(Locale.US, "%.2f GB",
            bytes / 1073741824.0);
    }

    @Override
    protected void onDestroy() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
