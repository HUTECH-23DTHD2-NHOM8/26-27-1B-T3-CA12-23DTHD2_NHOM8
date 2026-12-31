package vn.nhom8.alert.common;

/**
 * Một máy chủ cần giám sát (một dòng trong servers.csv: ten,host,port).
 *
 * Dùng record nên Java tự sinh constructor, getter (name(), host(), port()),
 * equals/hashCode và toString. Hai ServerTarget có cùng name, host, port là bằng nhau.
 *
 * @param name tên hiển thị, không chứa ký tự |
 * @param host tên miền hoặc địa chỉ IP
 * @param port cổng TCP (1 - 65535)
 */
public record ServerTarget(String name, String host, int port) {
}
