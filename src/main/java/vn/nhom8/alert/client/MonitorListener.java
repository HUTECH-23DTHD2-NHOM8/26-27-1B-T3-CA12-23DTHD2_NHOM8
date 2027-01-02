package vn.nhom8.alert.client;

import vn.nhom8.alert.common.StatusMessage;

/**
 * Giao diện lắng nghe sự kiện từ {@code Monitor}.
 *
 * Giao diện Swing ({@code ClientMain}) cài đặt interface này để:
 * - Cập nhật bảng hiển thị sau mỗi lần kiểm tra ({@link #onChecked(CheckResult)})
 * - Gửi tin qua {@code ServerConnection} và bật {@code AlertPopup} khi trạng thái đổi ({@link #onStatusChanged(StatusMessage)})
 *
 * Lưu ý: Các phương thức này có thể được gọi từ luồng kiểm tra nền, nên phía Swing cần bọc
 * cập nhật UI trong {@code SwingUtilities.invokeLater(...)}.
 */
public interface MonitorListener {

    /**
     * Được gọi sau mỗi lần kiểm tra một máy chủ (dù trạng thái có đổi hay không).
     *
     * @param r kết quả kiểm tra vừa thực hiện
     */
    void onChecked(CheckResult r);

    /**
     * Được gọi khi trạng thái của một máy chủ thay đổi
     * (bao gồm cả lần xác định trạng thái đầu tiên từ {@code null} sang {@code UP} hoặc {@code DOWN}).
     *
     * @param m thông điệp trạng thái sẵn sàng gửi lên server
     */
    void onStatusChanged(StatusMessage m);
}
