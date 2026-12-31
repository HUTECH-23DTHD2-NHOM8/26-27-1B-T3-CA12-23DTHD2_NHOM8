package vn.nhom8.alert.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vn.nhom8.alert.common.StatusMessage;

/** Kiểm tra AlertServer bằng socket thật trên máy (localhost). */
class AlertServerTest {

    /** Listener ghi lại mọi sự kiện để kiểm tra. */
    static class RecordingListener implements ServerListener {
        final List<StatusMessage> messages = new CopyOnWriteArrayList<>();
        final List<String> connected = new CopyOnWriteArrayList<>();
        final List<String> disconnected = new CopyOnWriteArrayList<>();
        volatile CountDownLatch messageLatch = new CountDownLatch(0);
        volatile CountDownLatch disconnectLatch = new CountDownLatch(0);

        @Override
        public void onStatus(StatusMessage m) {
            messages.add(m);
            messageLatch.countDown();
        }

        @Override
        public void onClientConnected(String addr) {
            connected.add(addr);
        }

        @Override
        public void onClientDisconnected(String addr) {
            disconnected.add(addr);
            disconnectLatch.countDown();
        }
    }

    private RecordingListener listener;
    private AlertServer server;

    @BeforeEach
    void setUp() {
        listener = new RecordingListener();
        server = new AlertServer(0, listener); // cổng 0: hệ điều hành chọn cổng trống
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    private static String line(String client, String status) {
        return "STATUS|" + client + "|Web|192.168.1.10|8000|" + status + "|2027-01-03 09:15:30";
    }

    private PrintWriter connect(Socket s) throws IOException {
        return new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    @Test
    void baClientGuiCungLuc_nhanDu() throws Exception {
        int clients = 3, perClient = 20;
        listener.messageLatch = new CountDownLatch(clients * perClient);
        listener.disconnectLatch = new CountDownLatch(clients);

        Thread[] threads = new Thread[clients];
        for (int i = 0; i < clients; i++) {
            String name = "May-" + i;
            threads[i] = new Thread(() -> {
                try (Socket s = new Socket("localhost", server.getPort()); PrintWriter out = connect(s)) {
                    for (int k = 0; k < perClient; k++) {
                        out.println(line(name, k % 2 == 0 ? "UP" : "DOWN"));
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join();
        }

        assertTrue(listener.messageLatch.await(5, TimeUnit.SECONDS), "Không nhận đủ tin");
        assertTrue(listener.disconnectLatch.await(5, TimeUnit.SECONDS), "Không báo đủ client ngắt");
        assertEquals(clients * perClient, listener.messages.size());
        assertEquals(clients, listener.connected.size());
    }

    @Test
    void tinRac_biBoQua_serverVanChay() throws Exception {
        listener.messageLatch = new CountDownLatch(2);
        try (Socket s = new Socket("localhost", server.getPort()); PrintWriter out = connect(s)) {
            out.println("abc|xyz");                    // giống lệnh PowerShell ở ảnh V6
            out.println(line("May-A", "DOWN"));        // tin đúng phía sau vẫn phải nhận
            out.println("x".repeat(100_000));          // dòng khổng lồ
            out.println("STATUS|A|B|h|99999|UP|2027-01-03 09:15:30"); // port sai
            out.println(line("May-A", "UP"));
        }
        assertTrue(listener.messageLatch.await(5, TimeUnit.SECONDS));
        assertEquals(2, listener.messages.size());

        // Server vẫn nhận client mới sau khi gặp tin rác
        listener.messageLatch = new CountDownLatch(1);
        try (Socket s = new Socket("localhost", server.getPort()); PrintWriter out = connect(s)) {
            out.println(line("May-B", "UP"));
        }
        assertTrue(listener.messageLatch.await(5, TimeUnit.SECONDS));
        assertTrue(server.isRunning());
    }

    @Test
    void clientNgatDotNgot_serverKhongSap() throws Exception {
        listener.disconnectLatch = new CountDownLatch(1);
        Socket s = new Socket("localhost", server.getPort());
        s.setSoLinger(true, 0); // đóng kiểu RST, giống client bị tắt ngang
        s.close();
        assertTrue(listener.disconnectLatch.await(5, TimeUnit.SECONDS));

        listener.messageLatch = new CountDownLatch(1);
        try (Socket s2 = new Socket("localhost", server.getPort()); PrintWriter out = connect(s2)) {
            out.println(line("May-C", "DOWN"));
        }
        assertTrue(listener.messageLatch.await(5, TimeUnit.SECONDS));
    }

    @Test
    void tenTiengViet_khongLoiFont() throws Exception {
        listener.messageLatch = new CountDownLatch(1);
        try (Socket s = new Socket("localhost", server.getPort()); PrintWriter out = connect(s)) {
            out.println("STATUS|Máy Vỹ|Web nhóm|192.168.1.10|8000|UP|2027-01-03 09:15:30");
        }
        assertTrue(listener.messageLatch.await(5, TimeUnit.SECONDS));
        assertEquals("Máy Vỹ", listener.messages.get(0).client());
        assertEquals("Web nhóm", listener.messages.get(0).target().name());
    }
}
