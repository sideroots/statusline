import dev.sideroots.core.check.Check;

// Tests for the entry point. Each test runs RenderMain in a separate JVM (see Program) and compares
// its exit code and everything it writes to standard output, so a second line or any other text
// fails the test.
//
// One input has a reset time, in 1970, so its countdown is "now" at any time of day. No other
// input has one, and so no output depends on the clock.

static final String INPUT = "{\"model\":{\"display_name\":\"Opus\"},\"context_window\":{\"used_percentage\":42}}";
static final String FULL = "{\"model\":{\"display_name\":\"Opus 5.5\"},\"effort\":{\"level\":\"high\"},"
        + "\"rate_limits\":{\"five_hour\":{\"used_percentage\":31},\"seven_day\":{\"used_percentage\":68}},"
        + "\"context_window\":{\"used_percentage\":42},\"cost\":{\"total_cost_usd\":12.35}}";
static final String INVALID_INPUT = "statusline: invalid input: ";

// The entries are made absolute, because the program runs in another directory.
static final String CLASS_PATH = Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
        .map(entry -> Path.of(entry).toAbsolutePath().toString())
        .collect(Collectors.joining(File.pathSeparator));

void main() throws IOException, URISyntaxException {
    Path scratch = Scratch.create();
    List<Check> checks;
    try {
        checks = checks(scratch, Program.in(scratch, Program.java(CLASS_PATH)));
    } finally {
        Scratch.delete(scratch);
    }
    System.exit(Check.report("statusline.RenderMain", checks));
}

List<Check> checks(Path scratch, Program program) throws URISyntaxException {
    Path classes = Path.of(Segments.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    Program plain = program.with("NO_COLOR", "1");

    return Parallel.run(List.of(
            // a render
            Parallel.check("prints the segments on one line, in order, with a separator between them",
                    () -> plain.run(FULL), Program.printed("Opus 5.5 HIGH | 5h 31% | 7d 68% | ctx 42% | $12.35")),
            Parallel.check("leaves out the segments that have nothing to show", () -> plain.run(INPUT),
                    Program.printed("Opus | ctx 42%")),
            Parallel.check("counts down from the current time",
                    () -> plain.run("{\"rate_limits\":{\"five_hour\":{\"used_percentage\":31,\"resets_at\":1}}}"),
                    Program.printed("? | 5h 31%(now) | ctx 0%")),
            Parallel.check("prints what docs/install.md shows for its example", () -> plain.run(INPUT),
                    new Program.Printed(0,
                            Samples.blockAfter("docs/install.md", "echo '" + INPUT + "' | ./run.sh\n```\n"))),
            Parallel.check("renders an input that is not an object as an input with no fields", () -> plain.run("[]"),
                    Program.printed("? | ctx 0%")),
            Parallel.check("reads the input as UTF-8, and writes UTF-8 in the C locale",
                    () -> plain.with("LC_ALL", "C").run("{\"model\":{\"display_name\":\"Opus β\"}}"),
                    Program.printed("Opus β | ctx 0%")),
            Parallel.check("ignores its arguments", () -> plain.run(INPUT, "--look", "look.json"),
                    Program.printed("Opus | ctx 42%")),

            Parallel.check("the README quotes the statement that lists the segments", () -> {
                String readme = Files.readString(Samples.root().resolve("README.md"));
                int start = readme.indexOf("```java\n") + "```java\n".length();
                String quoted = readme.substring(start, readme.indexOf("\n```", start));
                String source = Files.readString(Samples.root().resolve("render").resolve("RenderMain.java"));
                // Compared without the indentation, which the README does not keep.
                return unindented(source).contains(unindented(quoted));
            }, true),

            // colors
            Parallel.check("prints colors", () -> program.run(INPUT),
                    Program.printed("Opus | ctx " + Ansi.paint(Ansi.GREEN, "42%"))),
            Parallel.check("prints colors when NO_COLOR is empty", () -> program.with("NO_COLOR", "").run(INPUT),
                    Program.printed("Opus | ctx " + Ansi.paint(Ansi.GREEN, "42%"))),

            // input that is not JSON
            Parallel.check("reports input that is not JSON as an invalid input", () -> program.run("not json"),
                    Program.printed(INVALID_INPUT + "expected 'null' at offset 0")),
            Parallel.check("reports empty input as an invalid input", () -> program.run(""),
                    Program.printed(INVALID_INPUT + "unexpected end of document at offset 0")),
            Parallel.check("names a control character in the input by its code point", () -> program.run("\u001b[31m"),
                    Program.printed(INVALID_INPUT + "expected a value, got U+001B at offset 0")),
            Parallel.check("writes nothing to standard error for input that is not JSON", () -> {
                Path errors = scratch.resolve("no-trace.txt");
                program.withErrorsTo(errors).run("not json");
                return Files.readString(errors);
            }, ""),

            // any other failure. Without the library, the first use of Json throws an Error.
            Parallel.check("prints only the class name, and exits with 0, when the library is missing",
                    () -> program.withCommand(Program.java(classes.toString())).withoutErrors().run(INPUT),
                    Program.printed("statusline: NoClassDefFoundError")),
            Parallel.check("writes the stack trace to standard error when the library is missing", () -> {
                Path errors = scratch.resolve("trace.txt");
                program.withCommand(Program.java(classes.toString())).withErrorsTo(errors).run(INPUT);
                List<String> trace = Files.readAllLines(errors);
                boolean inMain = trace.stream().anyMatch(line -> line.startsWith(" at RenderMain.main("));
                return List.of(trace.getFirst(), inMain);
            }, List.of("java.lang.NoClassDefFoundError: dev/sideroots/core/json/Json", true))));
}

String unindented(String text) {
    return text.lines().map(String::strip).collect(Collectors.joining("\n"));
}
