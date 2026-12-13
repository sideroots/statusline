import module java.base;
import dev.sideroots.core.build.Project;

/// Builds and tests the status line.
///
///     java -cp out/core-java/out/sideroots-core.jar tools/Build.java build <repository root>
///     java -cp out/core-java/out/sideroots-core.jar tools/Build.java test <repository root>
///
/// `build.sh` and `test.sh` run this after `tools/Pin.java` has fetched the library. The steps come
/// from the library's `Project` class. This build has two more steps after the jar is packaged. It
/// records the JDK it runs on, and it trains the startup cache.
public final class Build extends Project {

    Build(Path root) {
        super("statusline", root);
    }

    public static void main(String[] args) {
        System.exit(Project.start(Build::new, args));
    }

    @Override
    protected List<Path> sources() {
        return List.of(root().resolve("render"));
    }

    @Override
    protected Path suites() {
        return root().resolve("render").resolve("test");
    }

    @Override
    protected List<Path> libraries() {
        return List.of(library());
    }

    @Override
    protected boolean build() {
        if (!super.build()) {
            return false;
        }
        recordJdk();
        train();
        return true;
    }

    /// Makes `out/jdk` a symbolic link to the JDK that runs this build. `run.sh` starts that JDK,
    /// whatever `JAVA_HOME` and `PATH` are when Claude Code calls it.
    private void recordJdk() {
        var link = out().resolve("jdk");
        try {
            Files.deleteIfExists(link);
            Files.createSymbolicLink(link, Path.of(System.getProperty("java.home")));
        } catch (IOException e) {
            throw new UncheckedIOException("cannot create " + link, e);
        }
    }

    /// Trains the startup cache, `out/statusline.aot`, by rendering the sample input once. If the
    /// training fails, the build prints a warning but still succeeds.
    private void train() {
        var cache = out().resolve("statusline.aot");
        var log = out().resolve("aot-training.log");
        try {
            Files.deleteIfExists(cache);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot remove " + cache, e);
        }
        // This must be exactly the class path that run.sh uses. The JVM won't load a cache that was
        // trained with a different one.
        var classpath = jar() + File.pathSeparator + library();
        var command = List.of(java().toString(), "-XX:AOTCacheOutput=" + cache, "-Xlog:disable",
                "-Xlog:all=warning:stderr", "-cp", classpath, "RenderMain");
        var render = new ProcessBuilder(command).directory(root().toFile())
                .redirectInput(root().resolve("samples").resolve("input.json").toFile())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(log.toFile());
        if (run(render) == 0 && nonEmpty(cache)) {
            say("trained " + root().relativize(cache));
            return;
        }
        warn("could not create the startup cache. The status line works without it, but every render is slower."
                + " See " + root().relativize(log));
    }

    private static boolean nonEmpty(Path file) {
        try {
            return Files.isRegularFile(file) && Files.size(file) > 0;
        } catch (IOException e) {
            return false;
        }
    }
}
