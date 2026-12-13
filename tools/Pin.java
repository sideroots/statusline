import module java.base;

/// Fetches and builds sideroots/core-java, the library the status line is built with.
///
///     java tools/Pin.java <repository root>
///
/// The `PIN` file has one line, with a release and its commit (`v0.1.0 <commit>`). The library is
/// cloned into `out/core-java`, checked out at that commit and built with its own `build.sh`. If the
/// clone has a tag named after the release, the tag must point to the same commit.
///
/// Nothing happens if the clone is already at that commit and its jar exists, so the network is only
/// needed for the first build and for the first build after `PIN` changes.
///
/// The library is cloned from GitHub. To clone it from somewhere else (a local clone, for example),
/// set `CORE_JAVA_SOURCE`.
///
/// The exit code is 0 if the library is built, 1 if a step failed and 2 if the arguments are wrong.
public final class Pin {
    private static final String SOURCE = "https://github.com/sideroots/core-java.git";

    // All 40 digits. An abbreviated hash can become ambiguous as the repository grows.
    private static final Pattern COMMIT = Pattern.compile("[0-9a-f]{40}");

    // The variables that tell git which repository to work on, from `git rev-parse --local-env-vars`.
    private static final Set<String> REPOSITORY_VARIABLES = Set.of("GIT_DIR", "GIT_WORK_TREE", "GIT_INDEX_FILE",
            "GIT_OBJECT_DIRECTORY", "GIT_ALTERNATE_OBJECT_DIRECTORIES", "GIT_COMMON_DIR", "GIT_PREFIX",
            "GIT_IMPLICIT_WORK_TREE", "GIT_GRAFT_FILE", "GIT_SHALLOW_FILE", "GIT_CONFIG", "GIT_CONFIG_PARAMETERS",
            "GIT_CONFIG_COUNT", "GIT_NO_REPLACE_OBJECTS", "GIT_REPLACE_REF_BASE");

    private static final int SUCCESS = 0;
    private static final int FAILED = 1;
    private static final int BAD_USAGE = 2;

    public static void main(String[] args) throws InterruptedException {
        if (args.length != 1) {
            System.err.println("usage: java tools/Pin.java <repository root>");
            System.exit(BAD_USAGE);
        }
        try {
            fetch(Path.of(args[0]).toAbsolutePath().normalize());
        } catch (IOException | IllegalStateException e) {
            System.err.println("statusline: cannot fetch sideroots/core-java: " + e.getMessage());
            System.exit(FAILED);
        }
    }

    private static void fetch(Path root) throws IOException, InterruptedException {
        var pin = Files.readString(root.resolve("PIN")).strip().split("\\s+");
        if (pin.length != 2 || !COMMIT.matcher(pin[1]).matches()) {
            throw new IllegalStateException("PIN must contain a release and its full commit hash, e.g. v0.1.0 <hash>");
        }
        var release = pin[0];
        var commit = pin[1];
        var library = root.resolve("out").resolve("core-java");
        var jar = library.resolve("out").resolve("sideroots-core.jar");
        if (Files.isRegularFile(jar) && output(library, "git", "rev-parse", "HEAD").map(commit::equals).orElse(false)) {
            return;
        }
        var source = Optional.ofNullable(System.getenv("CORE_JAVA_SOURCE"))
                .filter(Predicate.not(String::isBlank))
                .orElse(SOURCE);
        System.out.println("statusline: fetching sideroots/core-java " + release + " from " + source);
        delete(library);
        Files.createDirectories(library.getParent());
        run(root, "git", "clone", "--quiet", "--no-checkout", source, library.toString());
        run(library, "git", "checkout", "--quiet", "--detach", commit);
        output(library, "git", "rev-parse", "--verify", "--quiet", "refs/tags/" + release + "^{commit}")
                .filter(Predicate.not(commit::equals))
                .ifPresent(tag -> {
                    throw new IllegalStateException("PIN says " + release + " is commit " + commit + ", but the tag "
                            + release + " points to " + tag);
                });
        run(library, library.resolve("build.sh").toString());
        if (!Files.isRegularFile(jar)) {
            throw new IllegalStateException("the library's build did not produce " + root.relativize(jar));
        }
    }

    private static void run(Path directory, String... command) throws IOException, InterruptedException {
        var code = process(directory, command).inheritIO().start().waitFor();
        if (code != SUCCESS) {
            throw new IllegalStateException(String.join(" ", command) + " exited with code " + code);
        }
    }

    private static Optional<String> output(Path directory, String... command) throws IOException, InterruptedException {
        var process = process(directory, command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        var stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        return process.waitFor() == SUCCESS ? Optional.of(stdout) : Optional.empty();
    }

    private static ProcessBuilder process(Path directory, String... command) {
        var process = new ProcessBuilder(command).directory(directory.toFile());
        // A git hook, for example, runs with GIT_DIR set. With it, every git command here would
        // work on the hook's repository instead of the library's clone.
        process.environment().keySet().removeAll(REPOSITORY_VARIABLES);
        return process;
    }

    private static void delete(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }
        try (var walk = Files.walk(directory)) {
            for (var path : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
