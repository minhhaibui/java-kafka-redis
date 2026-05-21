import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Demo bug khi dùng mutable object làm key HashMap.
 *
 * Sau khi put, MUTATE key → hashCode() thay đổi → bucket cũ vẫn còn entry,
 * nhưng get() tính bucket mới → tìm không thấy. Entry "lost".
 *
 * Bài học: key của HashMap nên IMMUTABLE.
 */
public class MutableKeyBug {

    static class MutableKey {
        int id;
        MutableKey(int id) { this.id = id; }

        @Override public int hashCode() { return Objects.hash(id); }
        @Override public boolean equals(Object o) {
            return o instanceof MutableKey other && id == other.id;
        }
        @Override public String toString() { return "Key(" + id + ")"; }
    }

    public static void main(String[] args) {
        Map<MutableKey, String> map = new HashMap<>();
        MutableKey k = new MutableKey(1);
        map.put(k, "value-1");

        System.out.println("Before mutate, get(k) = " + map.get(k));   // value-1

        k.id = 2;  // ← MUTATE key

        System.out.println("After mutate, get(k) = " + map.get(k));    // null!
        System.out.println("map contains k? " + map.containsKey(k));   // false
        System.out.println("But map size = " + map.size());            // 1 — entry vẫn ở đó!
        map.forEach((key, val) -> System.out.println("  " + key + " -> " + val));
    }
}
