package vn.nhom8.alert.client;

import vn.nhom8.alert.common.ServerTarget;
import vn.nhom8.alert.common.Status;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Kết quả một lần kiểm tra kết nối tới một máy chủ (TCP + Ping).
 *
 * Dùng để cập nhật hiển thị lên bảng giao diện của Client sau mỗi chu kỳ 5 giây.
 *
 * @param target    máy chủ được kiểm tra (tên, host, port)
 * @param status    trạng thái hiện tại: {@code UP}, {@code DOWN}, hoặc {@code null} nếu mới lỗi 1-2 lần đầu (chưa xác định)
 * @param tcpMs     thời gian phản hồi TCP tính bằng mili-giây ({@code -1} nếu kết nối TCP thất bại)
 * @param pingOk    kết quả lệnh ping hệ thống ({@code true} nếu có {@code TTL=}, ngược lại {@code false})
 * @param failCount số lần kiểm tra TCP thất bại liên tiếp hiện tại (về {@code 0} khi TCP thành công)
 * @param time      thời điểm thực hiện kiểm tra
 */
public record CheckResult(
        ServerTarget target,
        Status status,
        long tcpMs,
        boolean pingOk,
        int failCount,
        LocalDateTime time) {

    /**
     * Kiểm tra các trường bắt buộc không được null.
     * Lưu ý: {@code status} được phép {@code null} khi chưa xác định trạng thái (mới lỗi 1-2 lần đầu).
     */
    public CheckResult {
        Objects.requireNonNull(target, "target không được null");
        Objects.requireNonNull(time, "time không được null");
        if (failCount < 0) {
            throw new IllegalArgumentException("failCount không được âm: " + failCount);
        }
    }
}
