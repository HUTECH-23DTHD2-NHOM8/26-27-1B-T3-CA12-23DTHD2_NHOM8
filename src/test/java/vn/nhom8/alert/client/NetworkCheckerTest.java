package vn.nhom8.alert.client;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test cho {@link NetworkChecker}.
 */
class NetworkCheckerTest {

    @Test
    void tcpThanhCongKhiCongDangMo() throws IOException {
        try (ServerSocket server = new ServerSocket(0)) {
            int port = server.getLocalPort();
            long ms = NetworkChecker.checkTcp("127.0.0.1", port);
            assertTrue(ms >= 0, "Kỳ vọng TCP thành công (>= 0 ms) nhưng nhận: " + ms);
        }
    }

    @Test
    void tcpThatBaiKhiCongDong() throws IOException {
        int closedPort;
        try (ServerSocket server = new ServerSocket(0)) {
            closedPort = server.getLocalPort();
        }
        long ms = NetworkChecker.checkTcp("127.0.0.1", closedPort, 500);
        assertEquals(-1, ms, "Cổng đã đóng phải trả về -1");
    }

    @Test
    void tcpTraVeTruMotKhiThamSoKhongHopLe() {
        assertEquals(-1, NetworkChecker.checkTcp(null, 80));
        assertEquals(-1, NetworkChecker.checkTcp("  ", 80));
        assertEquals(-1, NetworkChecker.checkTcp("127.0.0.1", 0));
        assertEquals(-1, NetworkChecker.checkTcp("127.0.0.1", 70000));
    }

    @Test
    void pingLocalhostThanhCongVaHostRongThatBai() {
        assertTrue(NetworkChecker.ping("127.0.0.1"), "Ping localhost phải thành công");
        assertFalse(NetworkChecker.ping(""));
        assertFalse(NetworkChecker.ping(null));
    }
}
