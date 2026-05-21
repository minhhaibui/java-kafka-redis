import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Demo TreeMap range query vs HashMap filter.
 *
 * TreeMap.subMap(30, 71)            ← built-in, O(log n) seek + walk
 * HashMap.entrySet().stream().filter ← O(n) full scan
 */
public class TreeMapRange {
    public static void main(String[] args) {
        TreeMap<Integer, String> tree = new TreeMap<>();
        HashMap<Integer, String> hash = new HashMap<>();
        for (int i = 1; i <= 100; i++) {
            tree.put(i, "v" + i);
            hash.put(i, "v" + i);
        }

        // TreeMap range
        Map<Integer, String> rangeTree = tree.subMap(30, 71);
        System.out.println("TreeMap range size: " + rangeTree.size()); // 41

        // HashMap filter (full scan)
        Map<Integer, String> rangeHash = hash.entrySet().stream()
                .filter(e -> e.getKey() >= 30 && e.getKey() < 71)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        System.out.println("HashMap filter size: " + rangeHash.size()); // 41

        // TreeMap đặc biệt: ceiling / floor
        System.out.println("Smallest key >= 25: " + tree.ceilingKey(25));  // 25
        System.out.println("Largest key <= 25: " + tree.floorKey(25));     // 25
        System.out.println("First / last: " + tree.firstKey() + " / " + tree.lastKey());
    }
}
