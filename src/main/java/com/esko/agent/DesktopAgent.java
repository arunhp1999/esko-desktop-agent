package com.esko.agent;

public class DesktopAgent {
    public static void main(String[] args) {
        IdleTimeTracker tracker = new IdleTimeTracker(60); // 60 seconds idle threshold
        tracker.start();

        // Keep the main thread alive
        while (true) {
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        }
    }
}
