package vn.nhom8.alert.server;

import vn.nhom8.alert.common.StatusMessage;

/**
 * AlertServer báo sự kiện ra ngoài qua interface này
 * (ServerMain và ServerFrame cài đặt để xử lý).
 *
 * LƯU Ý: các hàm được gọi từ luồng xử lý của từng client (nhiều luồng cùng lúc),
 * nên bên cài đặt phải an toàn đa luồng; cập nhật giao diện Swing phải dùng
 * SwingUtilities.invokeLater.
 */
public interface ServerListener {

    /** Nhận được một tin STATUS hợp lệ từ client. */
    void onStatus(StatusMessage m);

    /** Có client mới kết nối, addr dạng "ip:port". */
    void onClientConnected(String addr);

    /** Client đã ngắt kết nối (chủ động đóng hoặc mất mạng). */
    void onClientDisconnected(String addr);
}
