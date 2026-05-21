import java.util.ArrayList;
import java.util.List;

/**
 * Demo type erasure:
 *
 * 1. Runtime KHÔNG phân biệt List<String> vs List<Integer> — cả 2 đều là class List.
 * 2. Không overload được theo generic param.
 *
 * Uncomment đoạn dưới để xem compile error:
 *
 *   void process(List<String> list) {}
 *   void process(List<Integer> list) {}   // ERROR: same erasure as above
 *
 * Cách fix: đặt tên khác (processStrings, processInts) hoặc dùng wildcard.
 */
public class ErasureDemo {
    public static void main(String[] args) {
        List<String> a = new ArrayList<>();
        List<Integer> b = new ArrayList<>();

        // Runtime cả 2 đều là java.util.ArrayList
        System.out.println(a.getClass() == b.getClass());  // true

        // Cannot do: if (a instanceof List<String>)
        // Only: if (a instanceof List)
        System.out.println(a instanceof List);  // true
    }
}
