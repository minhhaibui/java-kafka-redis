import java.util.LinkedHashMap;
import java.util.Map;

/**
 * LRU cache implement bằng LinkedHashMap với accessOrder=true.
 *
 * Test scenario:
 *   put(A,1), put(B,2), put(C,3)
 *   get(A)              -> A trở thành most recently used
 *   put(D,4)            -> B bị evict (eldest)
 *   expected: {C, A, D}
 */
public class LruCache<K, V> extends LinkedHashMap<K, V> {
    private final int capacity;

    public LruCache(int capacity) {
        super(capacity, 0.75f, true); // accessOrder = true
        this.capacity = capacity;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        // TODO: return true khi size vượt capacity
        return false;
    }

    public static void main(String[] args) {
        LruCache<String, Integer> cache = new LruCache<>(3);
        cache.put("A", 1);
        cache.put("B", 2);
        cache.put("C", 3);
        cache.get("A");
        cache.put("D", 4);
        System.out.println(cache); // expect: {C=3, A=1, D=4}
    }
}
