import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;

/**
 * Demo race condition của HashMap.
 * Thử với HashMap rồi ConcurrentHashMap. So sánh size cuối.
 */
public class HashMapRaceCondition {
    public static void main(String[] args) throws InterruptedException {
        runTest(new HashMap<>(), "HashMap");
        runTest(new ConcurrentHashMap<>(), "ConcurrentHashMap");
    }

    static void runTest(Map<Integer, Integer> map, String name) throws InterruptedException {
        int threads = 10;
        int perThread = 10_000;
        CountDownLatch latch = new CountDownLatch(threads);

        for (int t = 0; t < threads; t++) {
            final int offset = t * perThread;
            new Thread(() -> {
                for (int i = 0; i < perThread; i++) {
                    map.put(offset + i, i);
                }
                latch.countDown();
            }).start();
        }
        latch.await();
        System.out.printf("%s -> expected %d, actual %d%n",
                name, threads * perThread, map.size());
    }
}
