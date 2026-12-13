import java.util.Optional;

public final class Check {
    enum Result { INVALID, MISSING, EMPTY, STALE, OK }
    record Stock(int free, long version) {}
    interface Store {
        Optional<Stock> find(String id);
        boolean take(String id, int qty, long version);
    }
    interface Service {
        Result borrow(String id, int qty);
    }
    static final class Fixture implements Store {
        private final Stock row;
        private final boolean accepted;
        int reads;
        int writes;
        int lastQty;
        long lastVersion;
        Fixture(Stock row, boolean accepted) {
            this.row = row;
            this.accepted = accepted;
        }
        public Optional<Stock> find(String id) {
            if (!"17".equals(id)) throw new AssertionError("wrong lookup id");
            reads++;
            return Optional.ofNullable(row);
        }
        public boolean take(String id, int qty, long version) {
            if (!"17".equals(id)) throw new AssertionError("wrong write id");
            writes++;
            lastQty = qty;
            lastVersion = version;
            return accepted;
        }
    }

    record Case(String label, Stock row, int qty, boolean accepted,
                Result expected, int reads, int writes) {}

    public static void main(String[] args) {
        if (args.length > 1 || (args.length == 1 && !"--answer".equals(args[0])))
            throw new IllegalArgumentException("Usage: java -cp build Check [--answer]");
        Stock book = new Stock(3, 41);
        Case[] tests = {
            new Case("invalid",book,0,true,Result.INVALID,0,0),
            new Case("missing",null,1,true,Result.MISSING,1,0),
            new Case("insufficient",book,4,true,Result.EMPTY,1,0),
            new Case("last copies",book,3,true,Result.OK,1,1),
            new Case("stale",book,1,false,Result.STALE,1,1),
            new Case("success",new Stock(5,82),2,true,Result.OK,1,1)
        };
        int failures = 0;
        for (var c : tests) {
            Fixture f = new Fixture(c.row(), c.accepted());
            Service service = args.length == 1 ? new Answer(f) : new Work(f);
            var actual = service.borrow("17", c.qty());
            boolean ok = actual == c.expected() && f.reads == c.reads() && f.writes == c.writes()
                && (c.writes() == 0 || (f.lastQty == c.qty() && f.lastVersion == c.row().version()));
            if (!ok) failures++;
            System.out.printf("%s %s expected=%s got=%s reads=%d writes=%d qty=%d version=%d%n",
                ok ? "PASS" : "FAIL", c.label(), c.expected(), actual, f.reads, f.writes, f.lastQty, f.lastVersion);
        }
        System.out.println("checks: " + tests.length);
        if (failures > 0) System.exit(1);
    }
}
