import dev.sideroots.core.check.Check;
import dev.sideroots.core.json.Json;

// Tests for run.sh. Each test runs a copy of the script in a temporary directory that looks like a
// built project. Its out/ directory has the classes of this test run in place of the jar, and a link
// to the JDK that runs this suite. JAVA_HOME points nowhere, to show that the script does not use it.

static final String INPUT = "{\"model\":{\"display_name\":\"Opus\"}}";
static final Program.Printed RENDERED = Program.printed("Opus | ctx " + Ansi.paint(Ansi.GREEN, "0%"));
static final Program.Printed CANNOT_START = Program.printed("statusline: could not start, see standard error."
        + " If nothing is built, run build.sh (it needs JDK 25 or newer).");

void main() throws IOException, URISyntaxException {
    Path scratch = Scratch.create();
    List<Check> checks;
    try {
        checks = checks(scratch);
    } finally {
        Scratch.delete(scratch);
    }
    System.exit(Check.report("statusline.Launcher", checks));
}

List<Check> checks(Path scratch) throws IOException, URISyntaxException {
    Path built = project(scratch.resolve("built"));
    Files.createSymbolicLink(built.resolve("out").resolve("jdk"), Path.of(System.getProperty("java.home")));
    Path unbuilt = project(scratch.resolve("unbuilt"));
    Path removed = project(scratch.resolve("removed"));
    Files.createSymbolicLink(removed.resolve("out").resolve("jdk"), scratch.resolve("no-jdk"));
    Path links = Files.createDirectory(scratch.resolve("links"));
    Path absolute = Files.createSymbolicLink(links.resolve("absolute"), built.resolve("run.sh"));
    Path relative = Files.createSymbolicLink(links.resolve("relative"), Path.of("..", "built", "run.sh"));
    // A link to a link, as a version manager makes.
    Path chained = Files.createSymbolicLink(links.resolve("chained"), relative.getFileName());
    // The JVM warns that there is no startup cache, and the shell that the JDK is missing. Neither
    // is part of a test.
    Program program = Program.in(scratch, List.of())
            .with("JAVA_HOME", scratch.resolve("no-jdk").toString())
            .withoutErrors();

    return Parallel.run(List.of(
            Parallel.check("starts the JDK that the build recorded, whatever JAVA_HOME says",
                    () -> run(program, built.resolve("run.sh")), RENDERED),
            Parallel.check("renders when it is called through a symbolic link", () -> run(program, absolute), RENDERED),
            Parallel.check("renders when it is called through a chain of relative links", () -> run(program, chained),
                    RENDERED),
            Parallel.check("prints one line and exits with 0 when nothing has been built",
                    () -> run(program, unbuilt.resolve("run.sh")), CANNOT_START),
            Parallel.check("prints one line and exits with 0 when the JDK that the build recorded is gone",
                    () -> run(program, removed.resolve("run.sh")), CANNOT_START)));
}

// Copies run.sh into a new directory and gives it the class path that the script expects.
Path project(Path directory) throws IOException, URISyntaxException {
    Path library = Files.createDirectories(directory.resolve("out").resolve("core-java").resolve("out"));
    Files.copy(Samples.root().resolve("run.sh"), directory.resolve("run.sh"), StandardCopyOption.COPY_ATTRIBUTES);
    Files.createSymbolicLink(directory.resolve("out").resolve("statusline.jar"), location(Segments.class));
    Files.createSymbolicLink(library.resolve("sideroots-core.jar"), location(Json.class));
    return directory;
}

Path location(Class<?> type) throws URISyntaxException {
    return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toAbsolutePath();
}

Program.Printed run(Program program, Path script) throws IOException, InterruptedException {
    return program.withCommand(List.of(script.toString())).run(INPUT);
}
