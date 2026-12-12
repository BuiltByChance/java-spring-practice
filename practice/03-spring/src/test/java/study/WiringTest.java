package study;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import static org.junit.jupiter.api.Assertions.*;

class WiringTest {
    @Test void pureConstructor() {
        var shelf = new Wiring.Shelf(id -> 8);
        assertEquals(8, shelf.left(1));
    }

    @Test void throughContainer() {
        try (var ctx = new AnnotationConfigApplicationContext(Wiring.class)) {
            var shelf = ctx.getBean(Wiring.Shelf.class);
            var trace = ctx.getBean(Wiring.Trace.class);
            assertSame(shelf, ctx.getBean("shelf"));
            assertEquals(2, shelf.left(1));
            assertEquals(1, trace.calls());
            assertEquals(4, shelf.twice(1));
            assertEquals(2, trace.calls());
            var direct = new Wiring.Shelf(ctx.getBean(Wiring.Stock.class));
            assertEquals(2, direct.left(1));
            assertEquals(2, trace.calls());
        }
    }
}
