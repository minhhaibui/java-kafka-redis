/**
 * Run with:
 *   java StackOverflowDemo
 *
 * Then tăng stack size:
 *   java -Xss2m StackOverflowDemo
 *
 * Quan sát: depth tăng bao nhiêu lần?
 */
public class StackOverflowDemo {
    static int depth = 0;

    static void recurse() {
        depth++;
        recurse(); // no base case
    }

    public static void main(String[] args) {
        try {
            recurse();
        } catch (StackOverflowError e) {
            System.out.println("StackOverflow at depth: " + depth);
        }
    }
}
