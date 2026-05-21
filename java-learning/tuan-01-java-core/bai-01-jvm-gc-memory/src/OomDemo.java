import java.util.ArrayList;
import java.util.List;

/**
 * Run with:
 *   javac OomDemo.java
 *   java -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=./dump.hprof OomDemo
 *
 * Sau khi crash, mở dump.hprof bằng VisualVM hoặc Eclipse MAT.
 */
public class OomDemo {
    public static void main(String[] args) {
        List<byte[]> leak = new ArrayList<>();
        int i = 0;
        while (true) {
            leak.add(new byte[1024 * 1024]); // 1MB
            i++;
            System.out.println("Allocated " + i + " MB");
        }
    }
}
