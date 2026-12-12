package study;

import java.util.concurrent.atomic.AtomicInteger;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
@EnableAspectJAutoProxy
public class Wiring {
    public interface Stock {
        int left(int id);
    }

    public static class Shelf {
        private final Stock stock;
        public Shelf(Stock stock) { this.stock = stock; }

        public int left(int id) { return stock.left(id); }

        public int twice(int id) { return left(id) + left(id); }
    }

    @Aspect
    public static class Trace {
        private final AtomicInteger total = new AtomicInteger();

        @Around("bean(shelf) && execution(public int *(..))")
        public Object count(ProceedingJoinPoint point) throws Throwable {
            total.incrementAndGet();
            return point.proceed();
        }

        public int calls() { return total.get(); }
    }

    @Bean Stock stock() { return id -> id == 1 ? 2 : 0; }
    @Bean Shelf shelf(Stock source) { return new Shelf(source); }
    @Bean Trace trace() { return new Trace(); }
}
