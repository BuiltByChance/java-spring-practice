final class Answer implements Check.Service {
    private final Check.Store store;

    Answer(Check.Store store) {
        this.store = store;
    }

    public Check.Result borrow(String id, int qty) {
        if (qty < 1) return Check.Result.INVALID;
        var maybe = store.find(id);
        if (maybe.isEmpty()) return Check.Result.MISSING;
        Check.Stock row = maybe.get();
        if (row.free() < qty) return Check.Result.EMPTY;
        return store.take(id, qty, row.version()) ? Check.Result.OK : Check.Result.STALE;
    }
}
