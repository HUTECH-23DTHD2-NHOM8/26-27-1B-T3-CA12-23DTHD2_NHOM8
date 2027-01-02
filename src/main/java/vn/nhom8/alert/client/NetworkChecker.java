package vn.nhom8.alert.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Lớp tiện ích kiểm tra kết nối mạng tới một máy chủ bằng TCP và Ping.
 *
 * Quy ước của nhóm:
 * - TCP timeout mặc định: 2 giây (2000 ms). TCP quyết định trạng thái UP/DOWN.
 * - Ping bằng lệnh Windows: {@code ping -n 1 -w 2000 <host>}, thành công khi kết quả có {@code TTL=}.
 *   Ping chỉ dùng để hiển thị phụ trợ, không quyết định UP/DOWN.
 */
public final class NetworkChecker {

    /** Thời gian chờ tối đa khi kết nối TCP (mili-giây). */
    public static final int TCP_TIMEOUT_MS = 2000;

    /** Thời gian chờ tối đa cho tiến trình lệnh ping hệ thống (giây). */
    private static final int PING_PROCESS_TIMEOUT_SECONDS = 3;

    private NetworkChecker() {
        // Lớp tiện ích chỉ chứa phương thức static, không cần khởi tạo đối tượng
    }

    /**
     * Kiểm tra kết nối TCP tới {@code host:port} với timeout mặc định {@value #TCP_TIMEOUT_MS} ms.
     *
     * @param host tên miền hoặc địa chỉ IP
     * @param port cổng TCP (1 - 65535)
     * @return thời gian phản hồi tính bằng mili-giây ({@code >= 0}) nếu thành công,
     *         hoặc {@code -1} nếu kết nối thất bại / quá thời gian chờ
     */
    public static long checkTcp(String host, int port) {
        return checkTcp(host, port, TCP_TIMEOUT_MS);
    }

    /**
     * Kiểm tra kết nối TCP tới {@code host:port} với timeout tùy chỉnh.
     *
     * @param host      tên miền hoặc địa chỉ IP
     * @param port      cổng TCP (1 - 65535)
     * @param timeoutMs thời gian chờ tối đa (mili-giây)
     * @return thời gian phản hồi (ms) nếu kết nối thành công, hoặc {@code -1} nếu thất bại
     */
    public static long checkTcp(String host, int port, int timeoutMs) {
        if (host == null || host.isBlank() || port < 1 || port > 65535 || timeoutMs <= 0) {
            return -1;
        }

        long startNs = System.nanoTime();
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host.trim(), port), timeoutMs);
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            return Math.max(0L, elapsedMs);
        } catch (IOException e) {
            return -1;
        }
    }

    /**
     * Kiểm tra ping tới {@code host} bằng lệnh hệ thống Windows: {@code ping -n 1 -w 2000 host}.
     *
     * @param host tên miền hoặc địa chỉ IP
     * @return {@code true} nếu đầu ra của lệnh ping có chứa {@code TTL=}, ngược lại {@code false}
     */
    public static boolean ping(String host) {
        if (host == null || host.isBlank()) {
            return false;
        }

        ProcessBuilder pb = new ProcessBuilder("ping", "-n", "1", "-w", "2000", host.trim());
        pb.redirectErrorStream(true);

        Process process = null;
        try {
            process = pb.start();
            boolean hasTtl = false;

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.toUpperCase().contains("TTL=")) {
                        hasTtl = true;
                    }
                }
            }

            boolean finished = process.waitFor(PING_PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            return hasTtl;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (process != null) {
                process.destroyForcibly();
            }
            return false;
        } catch (IOException e) {
            return false;
        }
    }
}
