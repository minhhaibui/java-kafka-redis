import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Output cuối tuần — race condition + 4 fix.
 * Mỗi cách tăng 1 counter từ 10 thread, mỗi thread 10000 lần. Expected: 100,000.
 */
public class Concurrency {

    static final int THREADS = 10;
    static final int PER_THREAD = 10_000;

    // ----- 1. UNSAFE (race condition) -----
    static int unsafeCount = 0;
    static void unsafeIncrement() { unsafeCount++; }

    // ----- 2. synchronized -----
    static int syncCount = 0;
    static synchronized void syncIncrement() { syncCount++; }

    // ----- 3. ReentrantLock -----
    static int lockCount = 0;
    static final ReentrantLock LOCK = new ReentrantLock();
    static void lockIncrement() {
        LOCK.lock();
        try { lockCount++; } finally { LOCK.unlock(); }
    }

    // ----- 4. AtomicInteger -----
    static final AtomicInteger atomicCount = new AtomicInteger(0);
    static void atomicIncrement() { atomicCount.incrementAndGet(); }

    // ----- 5. LongAdder (high contention) -----
    static final LongAdder adder = new LongAdder();
    static void adderIncrement() { adder.increment(); }

    public static void main(String[] args) throws InterruptedException {
        bench("unsafe", Concurrency::unsafeIncrement, () -> unsafeCount);
        bench("synchronized", Concurrency::syncIncrement, () -> syncCount);
        bench("ReentrantLock", Concurrency::lockIncrement, () -> lockCount);
        bench("AtomicInteger", Concurrency::atomicIncrement, atomicCount::get);
        bench("LongAdder", Concurrency::adderIncrement, () -> (int) adder.sum());
    }

    interface IntSupplier { int get(); }

    static void bench(String name, Runnable op, IntSupplier read) throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(THREADS);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        long start = System.nanoTime();
        for (int t = 0; t < THREADS; t++) {
            pool.submit(() -> {
                for (int i = 0; i < PER_THREAD; i++) op.run();
                latch.countDown();
            });
        }
        latch.await();
        long elapsed = (System.nanoTime() - start) / 1_000_000;
        pool.shutdown();
        System.out.printf("%-16s value=%d (expected %d) time=%dms%n",
                name, read.get(), THREADS * PER_THREAD, elapsed);
    }
}
