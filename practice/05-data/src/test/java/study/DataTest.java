package study;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DataTest {
    @Autowired EntityManager em;
    @Autowired StockMapper mapper;
    @Autowired TransactionTemplate tx;

    @Test void readAndChange() {
        tx.executeWithoutResult(status -> {
            Book book = new Book(1, 2);
            em.persist(book);
            em.flush();
            assertEquals(2, mapper.left(1));
            long version = book.revision();
            assertEquals(1, mapper.borrow(1, version));
            assertEquals(0, mapper.borrow(1, version));
            assertSame(book, em.find(Book.class, 1));
            assertEquals(2, book.left());
            em.refresh(book);
            assertEquals(1, book.left());
            assertEquals(version + 1, book.revision());
            book.restock();
            em.flush();
        });
        assertEquals(2, mapper.left(1));
    }

    @Test void rollbackIsShared() {
        tx.executeWithoutResult(status -> {
            Book book = new Book(2, 1);
            em.persist(book);
            em.flush();
            assertEquals(1, mapper.borrow(2, book.revision()));
            assertEquals(0, mapper.left(2));
            status.setRollbackOnly();
        });
        assertNull(mapper.left(2));
    }
}
