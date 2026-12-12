package study;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;

@Service
public class Inventory {
    private final Map<Integer, Integer> stock = new HashMap<>(Map.of(1, 2, 2, 0));

    public synchronized int left(int id) {
        var n = stock.get(id);
        if (n == null) throw new NoSuchElementException();
        return n;
    }

    public synchronized int borrow(int id, int count) {
        if (count < 1 || count > 3) throw new IllegalArgumentException();
        int n = left(id);
        if (n < count) throw new IllegalStateException();
        stock.put(id, n - count);
        return n - count;
    }
}
