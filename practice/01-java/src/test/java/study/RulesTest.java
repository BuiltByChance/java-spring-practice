package study;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RulesTest {
    @ParameterizedTest
    @CsvSource({"2,1,1", "2,2,0", "3,3,0", "10,3,7"})
    void keepsBalance(int stock, int count, int expected) {
        var result = Rules.borrow(stock, count);
        assertEquals(expected, result.left());
        assertEquals(stock, result.left() + result.borrowed());
    }

    @Test
    void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> Rules.borrow(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> Rules.borrow(2, 0));
        assertThrows(IllegalArgumentException.class, () -> Rules.borrow(6, 4));
    }

    @Test
    void rejectsEmptyShelf() {
        assertThrows(IllegalStateException.class, () -> Rules.borrow(0, 1));
    }
}
