final class Work implements Check.Service {
    private final Check.Store store;

    Work(Check.Store store) {
        this.store = store;
    }

    public Check.Result borrow(String id, int qty) {
        Check.Stock row = store.find(id).orElse(new Check.Stock(0, 0));
        if (row.free() <= qty) return Check.Result.EMPTY;
        store.take(id, qty, row.version());
        return Check.Result.OK;
    }
}
