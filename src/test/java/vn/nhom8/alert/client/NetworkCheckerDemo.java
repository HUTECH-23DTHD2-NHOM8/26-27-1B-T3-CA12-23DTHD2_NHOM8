package vn.nhom8.alert.client;

import java.io.IOException;
import java.net.ServerSocket;

/**
 * Chương trình chạy thử nhanh {@link NetworkChecker} trên console (không cần Maven).
 */
public class NetworkCheckerDemo {

    public static void main(String[] args) throws IOException {
        System.out.println("=== TEST KIỂM TRA TCP & PING ===");

        // 1. Test TCP tới cổng đang mở trên localhost
        try (ServerSocket server = new ServerSocket(0)) {
            int openPort = server.getLocalPort();
            long ms = NetworkChecker.checkTcp("127.0.0.1", openPort);
            System.out.println("[1] TCP 127.0.0.1:" + openPort + " (đang mở) -> " + ms + " ms");
        }

        // 2. Test TCP tới google.com:443
        long googleMs = NetworkChecker.checkTcp("google.com", 443);
        System.out.println("[2] TCP google.com:443 -> " + (googleMs >= 0 ? googleMs + " ms (UP)" : "Lỗi (-1)"));

        // 3. Test TCP tới cổng không tồn tại (timeout hoặc bị từ chối)
        long closedMs = NetworkChecker.checkTcp("127.0.0.1", 59999);
        System.out.println("[3] TCP 127.0.0.1:59999 (đóng) -> " + closedMs);

        // 4. Test Ping tới 127.0.0.1 và google.com
        boolean pingLocal = NetworkChecker.ping("127.0.0.1");
        boolean pingGoogle = NetworkChecker.ping("google.com");
        System.out.println("[4] Ping 127.0.0.1 -> " + (pingLocal ? "OK (có TTL=)" : "Thất bại"));
        System.out.println("[5] Ping google.com -> " + (pingGoogle ? "OK (có TTL=)" : "Thất bại"));
    }
}
