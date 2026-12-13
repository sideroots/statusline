import module java.base;
import dev.sideroots.core.check.Check;

/// Runs checks at the same time. A suite whose checks each start a process uses it, because such
/// checks spend their time waiting.
final class Parallel {

    /// Returns a check that [#run] will make with `Check.equal`.
    static Supplier<Check> check(String label, Check.Value<?, ?> actual, Object expected) {
        return () -> Check.equal(label, actual, expected);
    }

    /// Runs the checks and returns their results in the order of the list.
    static List<Check> run(List<Supplier<Check>> checks) {
        return checks.parallelStream().map(Supplier::get).toList();
    }
}
