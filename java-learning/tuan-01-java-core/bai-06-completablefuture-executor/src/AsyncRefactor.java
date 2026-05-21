import java.util.concurrent.*;

/**
 * Refactor sequential calls -> parallel với CompletableFuture.
 *
 * Sequential expected: ~1500ms (3 x 500ms)
 * Parallel   expected: ~1000ms (user 500ms, then orders+recs 500ms song song)
 */
public class AsyncRefactor {

    static final ExecutorService POOL = Executors.newFixedThreadPool(4);

    record User(long id, String name) {}
    record Order(long id, String item) {}
    record Recommendation(String name) {}

    static User fetchUser(long id) {
        sleep(500);
        return new User(id, "user-" + id);
    }

    static Order fetchOrders(long userId) {
        sleep(500);
        return new Order(userId, "item-" + userId);
    }

    static Recommendation fetchRecs(long userId) {
        sleep(500);
        return new Recommendation("rec-" + userId);
    }

    static String sequential(long id) {
        User u = fetchUser(id);
        Order o = fetchOrders(u.id());
        Recommendation r = fetchRecs(u.id());
        return u + " | " + o + " | " + r;
    }

    static String parallel(long id) throws Exception {
        // TODO:
        //   1. supplyAsync fetchUser
        //   2. thenCompose: khi có user, parallel fetchOrders + fetchRecs (allOf hoặc thenCombine)
        //   3. return string
        return "";
    }

    public static void main(String[] args) throws Exception {
        bench("sequential", () -> sequential(1));
        bench("parallel",   () -> parallel(1));
        POOL.shutdown();
    }

    interface Task<T> { T run() throws Exception; }
    static <T> void bench(String name, Task<T> task) throws Exception {
        long start = System.currentTimeMillis();
        T result = task.run();
        long elapsed = System.currentTimeMillis() - start;
        System.out.printf("%-12s %dms -> %s%n", name, elapsed, result);
    }

    static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
