package study;

public final class Rules {
    public record Balance(int left, int borrowed) {}

    public static Balance borrow(int stock, int count) {
        if (stock < 0 || count < 1 || count > 3) {
            throw new IllegalArgumentException("range");
        }
        if (stock < count) {
            throw new IllegalStateException("insufficient");
        }
        return new Balance(stock - count, count);
    }

    public static void main(String[] args) {
        System.out.println(borrow(2, 1));
    }
}
