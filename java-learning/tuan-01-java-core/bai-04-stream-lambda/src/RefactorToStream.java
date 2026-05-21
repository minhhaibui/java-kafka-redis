import java.util.*;
import java.util.stream.Collectors;

/**
 * Mỗi method dưới đây có 2 version: imperative (for-loop) và functional (stream).
 * Bài tập: implement version functional, so sánh với imperative.
 */
public class RefactorToStream {

    record Person(String name, int age, boolean active, double score) {}

    static List<Person> people = List.of(
            new Person("A", 25, true, 8.5),
            new Person("B", 30, false, 7.2),
            new Person("C", 25, true, 9.0),
            new Person("D", 40, true, 6.5),
            new Person("E", 30, false, 8.8)
    );

    // 1. Sum age of active people
    static int sumActiveAgeImperative() {
        int sum = 0;
        for (Person p : people) if (p.active()) sum += p.age();
        return sum;
    }

    static int sumActiveAgeStream() {
        // TODO
        return 0;
    }

    // 2. Group by age
    static Map<Integer, List<Person>> groupByAgeImperative() {
        Map<Integer, List<Person>> map = new HashMap<>();
        for (Person p : people) map.computeIfAbsent(p.age(), k -> new ArrayList<>()).add(p);
        return map;
    }

    static Map<Integer, List<Person>> groupByAgeStream() {
        // TODO
        return Map.of();
    }

    // 3. Max by score
    static Optional<Person> maxByScoreStream() {
        // TODO
        return Optional.empty();
    }

    // 4. Partition active/inactive
    static Map<Boolean, List<Person>> partitionActiveStream() {
        // TODO
        return Map.of();
    }

    // 5. Top 3 by score desc
    static List<Person> top3ByScoreStream() {
        // TODO
        return List.of();
    }

    public static void main(String[] args) {
        System.out.println(sumActiveAgeStream());
        System.out.println(groupByAgeStream());
        System.out.println(maxByScoreStream());
        System.out.println(partitionActiveStream());
        System.out.println(top3ByScoreStream());
    }
}
