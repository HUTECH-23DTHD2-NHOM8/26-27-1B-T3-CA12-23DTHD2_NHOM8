package vn.nhom8.alert.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/**
 * Tin nhắn trạng thái client gửi lên server qua TCP, mỗi tin là MỘT dòng:
 *
 * <pre>STATUS|client|tenMayChu|host|port|UP hoặc DOWN|yyyy-MM-dd HH:mm:ss</pre>
 *
 * Ví dụ: STATUS|May-Hung|Web nhom|192.168.1.10|8000|DOWN|2027-01-03 09:15:30
 */
public record StatusMessage(String client, ServerTarget target, Status status, LocalDateTime time) {

    /** Từ khóa đầu dòng của giao thức. */
    public static final String PREFIX = "STATUS";

    /** Ký tự phân cách các trường. */
    public static final String SEPARATOR = "|";

    /** Số trường trong một dòng hợp lệ. */
    private static final int FIELD_COUNT = 7;

    /** Định dạng thời gian dùng chung cho giao thức (và có thể dùng cho log). */
    public static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Compact constructor: chặn giá trị null ngay khi tạo đối tượng,
     * để lỗi lộ ra sớm thay vì đến lúc gửi mới bị NullPointerException.
     */
    public StatusMessage {
        Objects.requireNonNull(client, "client không được null");
        Objects.requireNonNull(target, "target không được null");
        Objects.requireNonNull(status, "status không được null");
        Objects.requireNonNull(time, "time không được null");
    }

    /**
     * Chuyển tin nhắn thành một dòng văn bản để gửi qua socket
     * (không có ký tự xuống dòng ở cuối, bên gửi tự thêm bằng println/newLine).
     */
    public String toLine() {
        return String.join(SEPARATOR,
                PREFIX,
                client,
                target.name(),
                target.host(),
                String.valueOf(target.port()),
                status.name(),
                time.format(TIME_FORMAT));
    }

    /**
     * Đọc một dòng nhận được từ socket thành StatusMessage.
     *
     * @param line dòng văn bản nhận được
     * @return tin nhắn hợp lệ
     * @throws IllegalArgumentException nếu dòng sai định dạng (server sẽ bắt lỗi này để bỏ tin)
     */
    public static StatusMessage parse(String line) {
        if (line == null) {
            throw new IllegalArgumentException("Dòng rỗng (null)");
        }
        // Bỏ khoảng trắng / \r thừa ở hai đầu (client Windows có thể gửi \r\n)
        String s = line.strip();

        // limit = -1 để giữ cả các trường rỗng ở cuối, ví dụ "a|b|" -> 3 phần
        String[] parts = s.split("\\|", -1);
        if (parts.length != FIELD_COUNT) {
            throw new IllegalArgumentException(
                    "Cần " + FIELD_COUNT + " trường nhưng có " + parts.length + ": " + line);
        }
        if (!PREFIX.equals(parts[0])) {
            throw new IllegalArgumentException("Dòng không bắt đầu bằng " + PREFIX + ": " + line);
        }

        String client = requireText(parts[1], "client");
        String name = requireText(parts[2], "tên máy chủ");
        String host = requireText(parts[3], "host");
        int port = parsePort(parts[4]);
        Status status = parseStatus(parts[5]);
        LocalDateTime time = parseTime(parts[6]);

        return new StatusMessage(client, new ServerTarget(name, host, port), status, time);
    }

    // ===================== Các hàm kiểm tra từng trường =====================

    private static String requireText(String value, String field) {
        String v = value.strip();
        if (v.isEmpty()) {
            throw new IllegalArgumentException("Trường " + field + " bị rỗng");
        }
        return v;
    }

    private static int parsePort(String value) {
        int port;
        try {
            port = Integer.parseInt(value.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Port không phải số: " + value);
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port ngoài khoảng 1-65535: " + port);
        }
        return port;
    }

    private static Status parseStatus(String value) {
        try {
            return Status.valueOf(value.strip());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Trạng thái phải là UP hoặc DOWN: " + value);
        }
    }

    private static LocalDateTime parseTime(String value) {
        try {
            return LocalDateTime.parse(value.strip(), TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Thời gian phải dạng yyyy-MM-dd HH:mm:ss: " + value);
        }
    }
}
