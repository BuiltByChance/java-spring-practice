package study;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "catalog_book")
public class Book {
    @Id private Integer id;
    private int stock;
    @Version private Long revision;

    protected Book() {}
    public Book(int id, int stock) {
        this.id = id;
        this.stock = stock;
    }
    public int left() { return stock; }
    public Long revision() { return revision; }
    public void restock() { stock++; }
}
