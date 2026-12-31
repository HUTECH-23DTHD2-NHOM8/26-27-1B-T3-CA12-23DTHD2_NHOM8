package vn.nhom8.alert.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Kiểm tra định dạng tin STATUS: tạo dòng, đọc dòng và bắt dòng sai. */
class StatusMessageTest {

    private static final LocalDateTime TIME = LocalDateTime.of(2027, 1, 3, 9, 15, 30);

    @Test
    void toLine_dungDinhDang() {
        StatusMessage m = new StatusMessage("May-Hung",
                new ServerTarget("Web nhóm", "192.168.1.10", 8000), Status.DOWN, TIME);
        assertEquals("STATUS|May-Hung|Web nhóm|192.168.1.10|8000|DOWN|2027-01-03 09:15:30", m.toLine());
    }

    @Test
    void parse_roiToLine_khongDoi() {
        String line = "STATUS|May-Long|Google|google.com|443|UP|2027-01-03 09:15:30";
        StatusMessage m = StatusMessage.parse(line);
        assertEquals("May-Long", m.client());
        assertEquals(new ServerTarget("Google", "google.com", 443), m.target());
        assertEquals(Status.UP, m.status());
        assertEquals(TIME, m.time());
        assertEquals(line, m.toLine());
    }

    @Test
    void parse_boQuaCRCuoiDong() {
        StatusMessage m = StatusMessage.parse("STATUS|A|B|h|80|UP|2027-01-03 09:15:30\r");
        assertEquals(80, m.target().port());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "abc|xyz",
            "HELLO|A|B|h|80|UP|2027-01-03 09:15:30",   // sai từ khóa đầu
            "STATUS|A|B|h|80|UP",                       // thiếu trường
            "STATUS|A|B|h|80|UP|2027-01-03 09:15:30|x", // thừa trường
            "STATUS||B|h|80|UP|2027-01-03 09:15:30",    // client rỗng
            "STATUS|A|B|h|abc|UP|2027-01-03 09:15:30",  // port không phải số
            "STATUS|A|B|h|70000|UP|2027-01-03 09:15:30",// port ngoài khoảng
            "STATUS|A|B|h|80|LOST|2027-01-03 09:15:30", // trạng thái sai
            "STATUS|A|B|h|80|UP|03/01/2027"             // thời gian sai
    })
    void parse_dongSai_nemIllegalArgumentException(String line) {
        assertThrows(IllegalArgumentException.class, () -> StatusMessage.parse(line));
    }

    @Test
    void parse_null_nemIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> StatusMessage.parse(null));
    }
}
