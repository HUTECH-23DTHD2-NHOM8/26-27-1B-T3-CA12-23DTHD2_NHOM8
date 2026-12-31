package vn.nhom8.alert.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import vn.nhom8.alert.common.StatusMessage;

/**
 * Server TCP nhận tin STATUS từ các client.
 *
 * Luồng xử lý:
 * 1. start(): mở ServerSocket ở cổng đã cho, tạo 1 luồng "accept" chạy nền.
 * 2. Luồng accept lặp vô hạn: chờ client kết nối (accept), mỗi client được giao
 *    cho 1 luồng riêng trong thread pool, rồi quay lại chờ client tiếp theo.
 * 3. Luồng của từng client: đọc từng dòng, parse thành StatusMessage.
 *    - Dòng hợp lệ  -> gọi listener.onStatus(m).
 *    - Dòng sai     -> in ra console rồi BỎ QUA, vẫn đọc tiếp dòng sau.
 *    - Client ngắt  -> đóng socket, gọi onClientDisconnected, luồng kết thúc.
 *    Lỗi của 1 client không ảnh hưởng client khác và không làm sập server.
 * 4. stop(): đóng ServerSocket (accept() bị đánh thức bằng SocketException),
 *    đóng mọi socket client, tắt thread pool.
 */
class AlertServer {

    /** Dòng dài hơn mức này bị coi là rác (chống client gửi chuỗi khổng lồ làm tràn bộ nhớ). */
    static final int MAX_LINE_LENGTH = 1024;

    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final int port;
    private final ServerListener listener;

    /** volatile: luồng gọi stop() và luồng accept cùng đọc biến này. */
    private volatile boolean running;
    private ServerSocket serverSocket;
    private Thread acceptThread;
    private ExecutorService clientPool;

    /** Danh sách socket client đang mở, để stop() đóng hết. Set an toàn đa luồng. */
    private final Set<Socket> clients = ConcurrentHashMap.newKeySet();

    /**
     * @param port cổng lắng nghe (theo quy ước là 5000; truyền 0 để hệ điều hành tự chọn, dùng khi test)
     * @param l    nơi nhận sự kiện (ServerMain)
     */
    AlertServer(int port, ServerListener l) {
        this.port = port;
        this.listener = l;
    }

    /**
     * Mở cổng và bắt đầu nhận kết nối. Hàm trả về ngay, việc nhận kết nối chạy ở luồng nền
     * nên không làm đơ giao diện.
     *
     * @throws UncheckedIOException nếu không mở được cổng (ví dụ cổng 5000 đang bị chương trình khác dùng)
     * @throws IllegalStateException nếu server đã chạy rồi
     */
    synchronized void start() {
        if (running) {
            throw new IllegalStateException("Server đang chạy");
        }
        try {
            // Mở cổng ngay tại đây để nếu lỗi thì người gọi biết liền
            serverSocket = new ServerSocket(port);
        } catch (IOException e) {
            throw new UncheckedIOException("Không mở được cổng " + port + ": " + e.getMessage(), e);
        }
        running = true;

        // Mỗi client một luồng. Cached pool tạo luồng mới khi cần, dùng lại luồng rảnh.
        AtomicInteger counter = new AtomicInteger();
        clientPool = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "client-" + counter.incrementAndGet());
            t.setDaemon(true); // không giữ chương trình sống khi cửa sổ chính đã đóng
            return t;
        });

        acceptThread = new Thread(this::acceptLoop, "accept-" + getPort());
        acceptThread.setDaemon(true);
        acceptThread.start();

        log("Server đang nghe cổng " + getPort());
    }

    /** Dừng server: đóng cổng, ngắt mọi client. Gọi nhiều lần cũng không sao. */
    synchronized void stop() {
        if (!running) {
            return;
        }
        running = false;
        closeQuietly(serverSocket); // accept() đang chờ sẽ ném SocketException và thoát vòng lặp
        for (Socket s : clients) {
            closeQuietly(s); // readLine() đang chờ sẽ ném lỗi, luồng client tự kết thúc
        }
        clientPool.shutdown();
        log("Server đã dừng");
    }

    /** Cổng thực tế đang nghe (khác port truyền vào khi dùng port 0 để test). */
    int getPort() {
        ServerSocket ss = serverSocket;
        return ss != null ? ss.getLocalPort() : port;
    }

    boolean isRunning() {
        return running;
    }

    // ============================== Luồng accept ==============================

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept(); // chặn tại đây tới khi có client
                clients.add(socket);
                clientPool.execute(() -> handleClient(socket));
            } catch (SocketException e) {
                // serverSocket bị đóng bởi stop() -> thoát bình thường
                if (running) {
                    log("Lỗi accept: " + e.getMessage());
                }
            } catch (IOException e) {
                // Lỗi khi nhận 1 kết nối không được làm chết cả server
                log("Lỗi accept: " + e.getMessage());
            }
        }
    }

    // ============================ Luồng mỗi client ============================

    private void handleClient(Socket socket) {
        String addr = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
        log("Client kết nối: " + addr);
        safeCall(() -> listener.onClientConnected(addr));

        try (socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

            // Bật keep-alive để hệ điều hành phát hiện client chết hẳn (rút dây mạng)
            socket.setKeepAlive(true);
            LineReader reader = new LineReader(in, MAX_LINE_LENGTH);

            String line;
            while ((line = reader.readLine()) != null) {
                if (reader.lastLineTooLong()) {
                    log("Bỏ tin sai từ " + addr + ": dòng dài quá " + MAX_LINE_LENGTH + " ký tự");
                    continue;
                }
                if (line.isBlank()) {
                    continue; // dòng trống thì bỏ qua, không cần báo
                }
                try {
                    StatusMessage m = StatusMessage.parse(line);
                    log("Nhận từ " + addr + ": " + m.toLine());
                    safeCall(() -> listener.onStatus(m));
                } catch (IllegalArgumentException e) {
                    log("Bỏ tin sai từ " + addr + ": \"" + shorten(line) + "\" (" + e.getMessage() + ")");
                }
            }
            // readLine() trả null: client đã đóng kết nối một cách bình thường
        } catch (IOException e) {
            // Client mất mạng / bị reset, hoặc server đang dừng
            if (running) {
                log("Mất kết nối với " + addr + ": " + e.getMessage());
            }
        } finally {
            clients.remove(socket);
            log("Client ngắt kết nối: " + addr);
            safeCall(() -> listener.onClientDisconnected(addr));
        }
    }

    // ================================ Tiện ích ================================

    /** Gọi listener, nếu listener lỗi thì chỉ in ra, không để luồng client chết theo. */
    private void safeCall(Runnable call) {
        try {
            call.run();
        } catch (RuntimeException e) {
            log("Lỗi khi xử lý sự kiện: " + e);
        }
    }

    private static String shorten(String s) {
        return s.length() <= 100 ? s : s.substring(0, 100) + "...";
    }

    private static void closeQuietly(AutoCloseable c) {
        if (c == null) {
            return;
        }
        try {
            c.close();
        } catch (Exception ignored) {
            // đang đóng thì lỗi cũng không cần xử lý
        }
    }

    private static void log(String msg) {
        System.out.println("[" + LocalTime.now().format(LOG_TIME) + "] [Server] " + msg);
    }

    /**
     * Đọc từng dòng nhưng giới hạn độ dài. BufferedReader.readLine() thường sẽ đọc cả dòng
     * vào bộ nhớ dù dài bao nhiêu, nên tự viết để dòng quá dài chỉ bị đọc bỏ, không lưu lại.
     */
    static final class LineReader {
        private final BufferedReader in;
        private final int max;
        private boolean tooLong;

        LineReader(BufferedReader in, int max) {
            this.in = in;
            this.max = max;
        }

        /** @return dòng tiếp theo (không gồm \r\n), hoặc null khi client đã đóng kết nối */
        String readLine() throws IOException {
            StringBuilder sb = new StringBuilder();
            tooLong = false;
            int c;
            while ((c = in.read()) != -1) {
                if (c == '\n') {
                    return finish(sb);
                }
                if (tooLong) {
                    continue; // đã quá dài thì đọc bỏ tới hết dòng
                }
                if (sb.length() >= max) {
                    tooLong = true;
                    sb.setLength(0);
                } else {
                    sb.append((char) c);
                }
            }
            // Hết dữ liệu: nếu còn dở 1 dòng không có \n ở cuối thì vẫn trả về dòng đó
            if (sb.length() == 0 && !tooLong) {
                return null;
            }
            return finish(sb);
        }

        boolean lastLineTooLong() {
            return tooLong;
        }

        private String finish(StringBuilder sb) {
            int len = sb.length();
            if (len > 0 && sb.charAt(len - 1) == '\r') {
                sb.setLength(len - 1); // bỏ \r của kiểu xuống dòng Windows
            }
            return sb.toString();
        }
    }
}
