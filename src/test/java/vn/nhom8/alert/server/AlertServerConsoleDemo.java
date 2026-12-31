package vn.nhom8.alert.server;

import java.util.Scanner;

import vn.nhom8.alert.common.StatusMessage;

/**
 * Chương trình chạy thử AlertServer bằng tay, chỉ in sự kiện ra console.
 * Nằm trong src/test nên KHÔNG đóng gói vào sản phẩm; ServerMain thật sẽ làm ở Issue sau.
 *
 * Chạy:
 * mvn test-compile exec:java "-Dexec.mainClass=vn.nhom8.alert.server.AlertServerConsoleDemo" "-Dexec.classpathScope=test"
 * Gõ Enter để dừng.
 */
public class AlertServerConsoleDemo {

    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;

        AlertServer server = new AlertServer(port, new ServerListener() {
            @Override
            public void onStatus(StatusMessage m) {
                System.out.println("  -> onStatus: " + m.client() + " / " + m.target().name()
                        + " (" + m.target().host() + ":" + m.target().port() + ") = " + m.status());
            }

            @Override
            public void onClientConnected(String addr) {
                System.out.println("  -> onClientConnected: " + addr);
            }

            @Override
            public void onClientDisconnected(String addr) {
                System.out.println("  -> onClientDisconnected: " + addr);
            }
        });

        server.start();
        System.out.println("Gõ Enter để dừng server...");
        new Scanner(System.in).nextLine();
        server.stop();
    }
}
