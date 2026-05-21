import java.util.ArrayList;
import java.util.List;

/**
 * Implement copy(src, dst) tuân thủ PECS.
 *
 * Producer = src (đọc T ra)     → ? extends T
 * Consumer = dst (ghi T vào)    → ? super T
 */
public class PecsDemo {

    public static <T> void copy(List<? extends T> src, List<? super T> dst) {
        // TODO: implement
    }

    public static void main(String[] args) {
        List<Integer> ints = new ArrayList<>(List.of(1, 2, 3));
        List<Number> nums = new ArrayList<>();
        copy(ints, nums); // expect nums == [1, 2, 3]
        System.out.println(nums);
    }
}
