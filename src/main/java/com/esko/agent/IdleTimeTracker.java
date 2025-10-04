package com.esko.agent;

import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinUser;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Timer;
import java.util.TimerTask;

public class IdleTimeTracker {

    private final int idleThreshold; // in seconds
    private final String backendUrl = "http://localhost:8080/api/events"; // Spring Boot backend

    private Timer timer;

    public IdleTimeTracker(int idleThreshold) {
        this.idleThreshold = idleThreshold;
        this.timer = new Timer(true);
    }

    public void start() {
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                long idleTime = getIdleTimeSeconds();
                if (idleTime >= idleThreshold) {
                    System.out.println("User is idle for " + idleTime + " seconds.");
                    sendEventToBackend("idle", idleTime);
                } else {
                    System.out.println("User active. Idle time: " + idleTime + " seconds.");
                    sendEventToBackend("active", idleTime);
                }
            }
        }, 0, 5000); // every 5 seconds
    }

    private long getIdleTimeSeconds() {
        WinUser.LASTINPUTINFO info = new WinUser.LASTINPUTINFO();

        // cbSize is int in modern JNA
        info.cbSize = info.size();

        if (User32.INSTANCE.GetLastInputInfo(info)) {
            // dwTime is int, convert to unsigned long
            long lastInputMillis = info.dwTime & 0xFFFFFFFFL;
            long currentTick = Kernel32.INSTANCE.GetTickCount64();
            long idleMillis = currentTick - lastInputMillis;
            return idleMillis / 1000L; // convert to seconds
        }

        return 0;
    }

    private void sendEventToBackend(String action, long duration) {
        try {
            String json = String.format(
                    "{\"userId\":\"U1\",\"product\":\"DesktopAgent\",\"action\":\"%s\",\"timestamp\":%d,\"duration\":%d}",
                    action, System.currentTimeMillis() / 1000, duration
            );

            URL url = new URL(backendUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");

            try (OutputStream os = conn.getOutputStream()) {
                os.write(json.getBytes(StandardCharsets.UTF_8));
            }

            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
                System.out.println("Failed to send event: HTTP " + responseCode);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
