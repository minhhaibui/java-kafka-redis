/**
 * Run with different GCs to compare:
 *   java -Xlog:gc* -XX:+UseSerialGC   GcCompare
 *   java -Xlog:gc* -XX:+UseParallelGC GcCompare
 *   java -Xlog:gc* -XX:+UseG1GC       GcCompare
 *   java -Xlog:gc* -XX:+UseZGC        GcCompare    (Java 15+)
 *
 * Quan sát:
 *  - Tổng pause time
 *  - Số lần Minor GC vs Full GC
 *  - Heap usage curve
 */
public class GcCompare {
    public static void main(String[] args) {
        long start = System.currentTimeMillis();
        // Tạo 10 triệu object — đa số thành garbage ngay sau vòng lặp
        for (int i = 0; i < 10_000_000; i++) {
            Object o = new Object();
            if (i % 1_000_000 == 0) {
                System.out.println("Created " + i + " objects");
            }
        }
        long elapsed = System.currentTimeMillis() - start;
        System.out.println("Total time: " + elapsed + " ms");
    }
}
