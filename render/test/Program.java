import module java.base;

/// Runs the status line as a separate process, the way Claude Code does, and returns what it
/// printed.
///
/// The process gets a small environment of its own and nothing from the environment of whoever runs
/// the tests, except `PATH`. Everything it reads and writes is under `scratch`, so the output does
/// not depend on the machine and nothing is left behind.
///
/// @param scratch   the directory that holds everything the process reads and writes
/// @param command   the command that starts the status line
/// @param directory the working directory
/// @param variables environment variables that are added to the process's own
/// @param errors    where the process's error output goes
record Program(Path scratch, List<String> command, Path directory, Map<String, String> variables,
        ProcessBuilder.Redirect errors) {

    /// What a process printed to standard output, and its exit code.
    record Printed(int exitCode, String output) {}

    /// Creates a program that runs in an empty directory. Its error output goes to the error output of
    /// the suite.
    static Program in(Path scratch, List<String> command) throws IOException {
        return new Program(scratch, command, Files.createDirectory(scratch.resolve("working")), Map.of(),
                ProcessBuilder.Redirect.INHERIT);
    }

    /// Returns the command that runs `RenderMain` with the `java` that runs this suite.
    static List<String> java(String classPath) {
        return List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp", classPath,
                "RenderMain");
    }

    /// Returns what a process prints when it writes these lines and nothing else, and exits with 0.
    static Printed printed(String... lines) {
        return new Printed(0, String.join("\n", lines) + "\n");
    }

    /// Returns this program with one more environment variable. The variable replaces one of the
    /// same name.
    Program with(String variable, String value) {
        Map<String, String> added = new HashMap<>(variables);
        added.put(variable, value);
        return new Program(scratch, command, directory, added, errors);
    }

    /// Returns this program with another command. [#run] adds its arguments to the command.
    Program withCommand(List<String> other) {
        return new Program(scratch, other, directory, variables, errors);
    }

    /// Returns this program with its error output written to `file`, which is created or overwritten.
    Program withErrorsTo(Path file) {
        return new Program(scratch, command, directory, variables, ProcessBuilder.Redirect.to(file.toFile()));
    }

    /// Returns this program with its error output discarded.
    Program withoutErrors() {
        return new Program(scratch, command, directory, variables, ProcessBuilder.Redirect.DISCARD);
    }

    /// Runs the command with `arguments` added and `input` on standard input, waits for it to end and
    /// returns what it printed.
    Printed run(String input, String... arguments) throws IOException, InterruptedException {
        List<String> full = Stream.concat(command.stream(), Arrays.stream(arguments)).toList();
        // The input comes from a file. The program can exit without reading it, and a write to a
        // pipe would then fail.
        ProcessBuilder builder = new ProcessBuilder(full).directory(directory.toFile())
                .redirectInput(Files.writeString(Files.createTempFile(scratch, "input-", ".json"), input).toFile())
                .redirectError(errors);
        Map<String, String> environment = builder.environment();
        environment.clear();
        environment.put("PATH", System.getenv("PATH"));
        environment.put("HOME", scratch.toString());
        environment.putAll(variables);
        Process process = builder.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new Printed(process.waitFor(), output);
    }
}
