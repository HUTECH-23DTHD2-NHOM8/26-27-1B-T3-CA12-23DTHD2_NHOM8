package vn.nhom8.alert.common;

/**
 * Trạng thái kết nối của một máy chủ được giám sát.
 * UP   : kết nối TCP thành công.
 * DOWN : lỗi TCP 3 lần liên tiếp.
 * (Khi chưa xác định được trạng thái thì phía client dùng giá trị null.)
 */
public enum Status {
    UP,
    DOWN
}
