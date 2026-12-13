import dev.sideroots.core.json.Json;

// The status line's entry point. Claude Code starts it through run.sh at every update.
//
// Input:       the JSON that Claude Code writes to standard input. Arguments are ignored.
// Environment: NO_COLOR leaves the colors out if it is set and not empty (https://no-color.org/).
// Output:      one line on standard output. The exit code is always 0.
//
// To change what the line shows, change the list of segments in main and run build.sh.

static final String SEPARATOR = " | ";

void main() {
    try {
        String document = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
        // Parsed here, not in a method that returns a Json. The launcher loads the types in this
        // class's method signatures before it calls main, so a missing library would end the
        // program uncaught.
        Json input;
        try {
            input = Json.parse(document);
        } catch (IllegalArgumentException e) {
            print("statusline: invalid input: " + Printable.sanitize(e.getMessage()));
            return;
        }
        String noColor = System.getenv("NO_COLOR");
        var segments = new Segments(input, Instant.now(), noColor == null || noColor.isEmpty());

        // The line, in order. A segment with nothing to show is left out.
        print(join(segments.model(), // Opus 5.5 HIGH
                segments.fiveHour(), // 5h 31%(2h14m)
                segments.sevenDay(), // 7d 68%(3d+4h)
                segments.context(), // ctx 42%
                segments.cost())); // $12.35
    } catch (Throwable e) {
        // Claude Code hides the status line if its command fails, so nothing is left uncaught, not
        // even an Error.
        print("statusline: " + e.getClass().getSimpleName());
        trace(e);
    }
}

@SafeVarargs
static String join(Optional<String>... segments) {
    return Arrays.stream(segments).flatMap(Optional::stream).collect(Collectors.joining(SEPARATOR));
}

// To standard error, where `claude --debug` logs it.
static void trace(Throwable e) {
    var trace = new StringWriter();
    e.printStackTrace(new PrintWriter(trace));
    trace.toString().lines().map(Printable::sanitize).forEach(System.err::println);
}

// As UTF-8 bytes. println would encode the line for the locale, and write a "?" for every
// character that the locale's encoding doesn't have.
static void print(String line) {
    System.out.writeBytes((line + System.lineSeparator()).getBytes(StandardCharsets.UTF_8));
}
