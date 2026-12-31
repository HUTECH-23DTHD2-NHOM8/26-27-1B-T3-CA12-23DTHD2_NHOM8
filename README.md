# 26-27-1B-T3-CA12-23DTHD2_NHOM8

Đồ án học phần **Lập trình mạng máy tính** – Đề 4: **Ứng dụng Giám sát và Cảnh báo Kết nối mạng**.

Client liên tục kiểm tra kết nối (TCP/Ping) tới danh sách máy chủ quan trọng, gửi trạng thái về server qua TCP cổng 5000. Khi máy chủ mất kết nối thì cảnh báo bằng popup (client) và email (server).

## Công nghệ

Java 17, Maven, Swing, Socket TCP, Jakarta Mail (Angus Mail).

## Cấu trúc

```
src/main/java/vn/nhom8/alert/
├── common/   Status, ServerTarget, StatusMessage (giao thức dùng chung)
├── client/   Monitor, ServerConnection, giao diện client, AlertPopup, ClientMain
└── server/   AlertServer, ServerListener, EventLogger, EmailSender, ServerFrame, ServerMain
```

## Giao thức

Mỗi tin một dòng, gửi qua TCP cổng 5000:

```
STATUS|client|tenMayChu|host|port|UP hoặc DOWN|yyyy-MM-dd HH:mm:ss
```

## Cách chạy

1. Cài JDK 17 và Maven 3.9+.
2. Copy `config.example.properties` thành `config.properties` và điền thông tin (không commit file này).
3. Chạy test: `mvn test`
4. Chạy server: `mvn compile exec:java "-Dexec.mainClass=vn.nhom8.alert.server.ServerMain"`
5. Chạy client: `mvn compile exec:java "-Dexec.mainClass=vn.nhom8.alert.client.ClientMain"`

## Bảng đóng góp

| MSSV | Họ và tên | Công việc đã thực hiện | Pull Requests |
|---|---|---|---|
| 2380601255 | Thân Hoàng Gia Long | Popup, email, log, báo cáo | |
| 2380602620 | Dương Chí Vỹ | Khung project, common, server, socket | |
| 2380603903 | Ngô Khánh Hưng | Kiểm tra TCP/Ping đa luồng, kết nối từ client | |
| 2380602256 | Phạm Ngọc Tình | Giao diện Swing, lưu danh sách máy chủ, slide | |
