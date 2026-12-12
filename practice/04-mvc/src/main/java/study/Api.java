package study;

import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/books")
public class Api {
    private final Inventory inventory;
    public Api(Inventory inventory) { this.inventory = inventory; }

    public record Request(int count) {}
    public record Stock(int id, int left) {}
    public record Problem(String error) {}

    @GetMapping("/{id}")
    public Stock read(@PathVariable("id") int id) {
        return new Stock(id, inventory.left(id));
    }

    @PostMapping("/{id}/borrow")
    public Stock borrow(@PathVariable("id") int id, @RequestBody Request body) {
        return new Stock(id, inventory.borrow(id, body.count()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Problem missing() { return new Problem("missing"); }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Problem invalid() { return new Problem("count must be 1..3"); }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Problem conflict() { return new Problem("not enough copies"); }
}
