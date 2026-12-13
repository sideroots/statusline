import dev.sideroots.core.check.Check;
import dev.sideroots.core.json.Json;

// Tests for the segments. Each test gives a segment an input and a fixed time, and compares the
// text it returns. Colors are off unless the test is about them.

static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

void main() {
    System.exit(Check.report("statusline.Segments", List.of(
            // the model
            Check.equal("shows the model's name and the effort in upper case",
                    () -> plain("{\"model\":{\"display_name\":\"Opus 5.5\"},\"effort\":{\"level\":\"high\"}}").model(),
                    Optional.of("Opus 5.5 HIGH")),
            Check.equal("shows the name alone when the input has no effort",
                    () -> plain("{\"model\":{\"display_name\":\"Opus 5.5\"}}").model(), Optional.of("Opus 5.5")),
            Check.equal("shows ? when the input has no model", () -> plain("{}").model(), Optional.of("?")),
            Check.equal("shows ? for a blank name, and leaves out a blank effort",
                    () -> plain("{\"model\":{\"display_name\":\" \"},\"effort\":{\"level\":\"\"}}").model(),
                    Optional.of("?")),
            Check.equal("treats a name that is not a string as missing",
                    () -> plain("{\"model\":{\"display_name\":5}}").model(), Optional.of("?")),
            Check.equal("replaces an escape character in the name and in the effort with a space",
                    () -> plain("{\"model\":{\"display_name\":\"Op\\u001bus\"},\"effort\":{\"level\":\"hi\\u001bgh\"}}")
                            .model(),
                    Optional.of("Op us HI GH")),
            Check.equal("replaces a delete character and a C1 control character with a space",
                    () -> plain("{\"model\":{\"display_name\":\"A\\u007fB\\u009bC\"}}").model(), Optional.of("A B C")),

            // the rate limit windows
            Check.equal("shows the five-hour window as 5h and the seven-day window as 7d",
                    () -> List.of(plain(fiveHour(31)).fiveHour(), plain(sevenDay(68)).sevenDay()),
                    List.of(Optional.of("5h 31%"), Optional.of("7d 68%"))),
            Check.equal("leaves out a window that the input has no data for",
                    () -> List.of(plain("{}").fiveHour(), plain(fiveHour(31)).sevenDay()),
                    List.of(Optional.empty(), Optional.empty())),
            Check.equal("rounds a window at 99.6 down to 99%", () -> plain(fiveHour(99.6)).fiveHour(),
                    Optional.of("5h 99%")),
            Check.equal("shows a window above 100 as 100%, and a negative one as 0%",
                    () -> List.of(plain(fiveHour(150)).fiveHour(), plain(fiveHour(-3)).fiveHour()),
                    List.of(Optional.of("5h 100%"), Optional.of("5h 0%"))),

            // the time until a reset
            Check.equal("shows the minutes until a reset in less than an hour",
                    () -> plain(resetIn(Duration.ofMinutes(45))).fiveHour(), Optional.of("5h 1%(45m)")),
            Check.equal("shows the hours and minutes until a reset in less than a day",
                    () -> plain(resetIn(Duration.ofMinutes(134))).fiveHour(), Optional.of("5h 1%(2h14m)")),
            Check.equal("shows the days and hours until a reset in a day or more",
                    () -> plain(resetIn(Duration.ofHours(76))).fiveHour(), Optional.of("5h 1%(3d+4h)")),
            Check.equal("shows <1m in the last minute", () -> plain(resetIn(Duration.ofSeconds(59))).fiveHour(),
                    Optional.of("5h 1%(<1m)")),
            Check.equal("changes the unit at one minute, at one hour and at one day",
                    () -> Stream
                            .of(Duration.ofSeconds(60), Duration.ofSeconds(3599), Duration.ofHours(1),
                                    Duration.ofDays(1).minusSeconds(1), Duration.ofDays(1))
                            .map(left -> plain(resetIn(left)).fiveHour().orElseThrow())
                            .toList(),
                    List.of("5h 1%(1m)", "5h 1%(59m)", "5h 1%(1h0m)", "5h 1%(23h59m)", "5h 1%(1d+0h)")),
            Check.equal("shows now once the reset time has passed",
                    () -> List.of(plain(resetIn(Duration.ZERO)).fiveHour(),
                            plain(resetIn(Duration.ofHours(-3))).fiveHour()),
                    List.of(Optional.of("5h 1%(now)"), Optional.of("5h 1%(now)"))),
            Check.equal("shows no time for a reset that is more than eight days away",
                    () -> List.of(plain(resetIn(Duration.ofDays(8))).fiveHour(),
                            plain(resetIn(Duration.ofDays(8).plusSeconds(1))).fiveHour()),
                    List.of(Optional.of("5h 1%(8d+0h)"), Optional.of("5h 1%"))),

            // the context
            Check.equal("rounds a context of 42.7 down to 42%", () -> plain(context(42.7)).context(),
                    Optional.of("ctx 42%")),
            Check.equal("shows a context of 0% when the input has none", () -> plain("{}").context(),
                    Optional.of("ctx 0%")),
            Check.equal("shows a context above 100 as 100%",
                    () -> List.of(plain(context(150)).context(), plain(context(1e300)).context()),
                    List.of(Optional.of("ctx 100%"), Optional.of("ctx 100%"))),

            // the cost
            Check.equal("shows the cost in dollars and cents, rounded to the cent",
                    () -> List.of(plain(cost(12.3456)).cost(), plain(cost(3)).cost(), plain(cost(0.005)).cost()),
                    List.of(Optional.of("$12.35"), Optional.of("$3.00"), Optional.of("$0.01"))),
            Check.equal("shows a cost of 0 as $0.00", () -> plain(cost(0)).cost(), Optional.of("$0.00")),
            Check.equal("leaves out the cost when the input has none, and a negative cost",
                    () -> List.of(plain("{}").cost(), plain(cost(-1)).cost()),
                    List.of(Optional.empty(), Optional.empty())),
            Check.equal("leaves out a cost that is too large to count in cents", () -> plain(cost(1e300)).cost(),
                    Optional.empty()),

            // colors
            Check.equal("shows a window in green below 50, in yellow from 50 to 79 and in red from 80",
                    () -> List.of(colored(fiveHour(49)).fiveHour(), colored(fiveHour(50)).fiveHour(),
                            colored(fiveHour(79)).fiveHour(), colored(fiveHour(80)).fiveHour()),
                    List.of(Optional.of("5h " + Ansi.paint(Ansi.GREEN, "49%")),
                            Optional.of("5h " + Ansi.paint(Ansi.YELLOW, "50%")),
                            Optional.of("5h " + Ansi.paint(Ansi.YELLOW, "79%")),
                            Optional.of("5h " + Ansi.paint(Ansi.RED, "80%")))),
            Check.equal("shows the context in green below 50, in yellow from 50 to 79 and in red from 80",
                    () -> List.of(colored(context(49)).context(), colored(context(50)).context(),
                            colored(context(79)).context(), colored(context(80)).context()),
                    List.of(Optional.of("ctx " + Ansi.paint(Ansi.GREEN, "49%")),
                            Optional.of("ctx " + Ansi.paint(Ansi.YELLOW, "50%")),
                            Optional.of("ctx " + Ansi.paint(Ansi.YELLOW, "79%")),
                            Optional.of("ctx " + Ansi.paint(Ansi.RED, "80%")))),
            Check.equal("shows the time until a reset in dim",
                    () -> colored(resetIn(Duration.ofMinutes(45))).fiveHour(),
                    Optional.of("5h " + Ansi.paint(Ansi.GREEN, "1%") + Ansi.paint(Ansi.DIM, "(45m)"))),
            Check.equal("gives the model and the cost no color",
                    () -> List.of(colored("{\"model\":{\"display_name\":\"Opus\"}}").model(), colored(cost(3)).cost()),
                    List.of(Optional.of("Opus"), Optional.of("$3.00"))),

            // the sample input, at a time before both of its reset times
            Check.equal("renders the five segments of samples/input.json", () -> {
                var sample = new Segments(Samples.input(), Instant.ofEpochSecond(1_738_400_000L), false);
                return List.of(sample.model(), sample.fiveHour(), sample.sevenDay(), sample.context(), sample.cost());
            }, List.of(Optional.of("Opus HIGH"), Optional.of("5h 23%(7h6m)"), Optional.of("7d 41%(5d+7h)"),
                    Optional.of("ctx 8%"), Optional.of("$0.01"))))));
}

Segments plain(String input) {
    return new Segments(Json.parse(input), NOW, false);
}

Segments colored(String input) {
    return new Segments(Json.parse(input), NOW, true);
}

String fiveHour(double used) {
    return "{\"rate_limits\":{\"five_hour\":{\"used_percentage\":" + used + "}}}";
}

String sevenDay(double used) {
    return "{\"rate_limits\":{\"seven_day\":{\"used_percentage\":" + used + "}}}";
}

// A five-hour window at 1% that resets `left` after NOW.
String resetIn(Duration left) {
    return "{\"rate_limits\":{\"five_hour\":{\"used_percentage\":1,\"resets_at\":" + NOW.plus(left).getEpochSecond()
            + "}}}";
}

String context(double used) {
    return "{\"context_window\":{\"used_percentage\":" + used + "}}";
}

String cost(double dollars) {
    return "{\"cost\":{\"total_cost_usd\":" + dollars + "}}";
}
