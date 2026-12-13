import module java.base;
import dev.sideroots.core.json.Json;

/// The segments of the status line. Each method reads its fields from Claude Code's input and
/// returns the segment's text, or empty if the input has nothing to show for it.
///
/// @param input the JSON document from Claude Code
/// @param now   the current time, used to work out how long it is until a rate limit window resets
/// @param color `false` to leave the colors out
record Segments(Json input, Instant now, boolean color) {

    private static final int YELLOW_FROM = 50;
    private static final int RED_FROM = 80;
    private static final int FULL = 100;
    private static final long CENTS_PER_DOLLAR = 100;

    // No window is longer than seven days. The eighth day allows for a clock that is wrong.
    private static final long LONGEST_COUNTDOWN = Duration.ofDays(8).toSeconds();

    /// Returns the model's name and the reasoning effort, e.g. `Opus 5.5 HIGH`. The name is `?` if the
    /// input has none. The effort is left out if the input has none, which is the case for a model
    /// without effort levels.
    Optional<String> model() {
        String name = text("model.display_name").orElse("?");
        return Optional.of(text("effort.level").map(level -> name + " " + level.toUpperCase(Locale.ROOT)).orElse(name));
    }

    /// Returns how much of the five-hour rate limit window is used and the time until it resets, e.g.
    /// `5h 31%(2h14m)`.
    Optional<String> fiveHour() {
        return window("5h", "rate_limits.five_hour");
    }

    /// Returns how much of the seven-day rate limit window is used and the time until it resets, e.g.
    /// `7d 68%(3d+4h)`.
    Optional<String> sevenDay() {
        return window("7d", "rate_limits.seven_day");
    }

    /// Returns how full the context window is, e.g. `ctx 42%`. It is `ctx 0%` if the input doesn't say.
    Optional<String> context() {
        int percent = input.number("context_window.used_percentage").map(Segments::percent).orElse(0);
        return Optional.of("ctx " + colored(percent));
    }

    /// Returns the session's estimated cost in dollars, e.g. `$12.35`. A cost that is negative, or too
    /// large to count in cents, is left out.
    Optional<String> cost() {
        return input.number("cost.total_cost_usd")
                .filter(cost -> cost >= 0 && cost * CENTS_PER_DOLLAR < Long.MAX_VALUE)
                .map(Segments::money);
    }

    private Optional<String> window(String label, String path) {
        return input.number(path + ".used_percentage").map(Segments::percent).map(percent -> {
            String reset = countdown(path).map(left -> paint(Ansi.DIM, "(" + left + ")")).orElse("");
            return label + " " + colored(percent) + reset;
        });
    }

    // Returns the time left until a window resets as `<1m`, `45m`, `1h30m` or `2d+4h`, or as `now`
    // if the reset time has passed. Returns empty if the window has no reset time or the time is
    // further away than a window can be long.
    private Optional<String> countdown(String path) {
        return input.number(path + ".resets_at")
                .map(resetsAt -> resetsAt - now.getEpochSecond())
                .filter(seconds -> seconds <= LONGEST_COUNTDOWN)
                .map(seconds -> {
                    if (seconds <= 0) {
                        return "now";
                    }
                    Duration left = Duration.ofSeconds(seconds.longValue());
                    if (left.toDays() > 0) {
                        return left.toDays() + "d+" + left.toHoursPart() + "h";
                    }
                    if (left.toHours() > 0) {
                        return left.toHours() + "h" + left.toMinutesPart() + "m";
                    }
                    return left.toMinutes() > 0 ? left.toMinutes() + "m" : "<1m";
                });
    }

    // A string of the input, with its control characters replaced (see Printable). A blank string
    // counts as missing.
    private Optional<String> text(String path) {
        return input.text(path).map(Printable::sanitize).filter(Predicate.not(String::isBlank));
    }

    private String colored(int percent) {
        String sgr = percent >= RED_FROM ? Ansi.RED : percent >= YELLOW_FROM ? Ansi.YELLOW : Ansi.GREEN;
        return paint(sgr, percent + "%");
    }

    private String paint(String sgr, String text) {
        return color ? Ansi.paint(sgr, text) : text;
    }

    private static int percent(double value) {
        // Rounded down, so that a window doesn't show 100% before it is full.
        return (int) Math.floor(Math.clamp(value, 0.0, FULL));
    }

    private static String money(double dollars) {
        // Formatted by hand. String.format is slow at startup.
        long cents = Math.round(dollars * CENTS_PER_DOLLAR);
        long remainder = cents % CENTS_PER_DOLLAR;
        return "$" + cents / CENTS_PER_DOLLAR + "." + (remainder < 10 ? "0" : "") + remainder;
    }
}
