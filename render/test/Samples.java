import module java.base;
import dev.sideroots.core.json.Json;

/// Gives the tests access to the project's files.
final class Samples {

    private static final String SAMPLES = "samples";

    /// Returns the project's root directory. The tests can be run from any directory, so the root is
    /// found by walking up from the compiled classes to the first directory that contains `samples`.
    ///
    /// @throws IllegalStateException if there is no such directory
    static Path root() {
        try {
            var compiled = Path.of(Samples.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return Stream.iterate(compiled, Objects::nonNull, Path::getParent)
                    .filter(directory -> Files.isDirectory(directory.resolve(SAMPLES)))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("no " + SAMPLES + " directory above " + compiled));
        } catch (URISyntaxException e) {
            throw new IllegalStateException("cannot find the compiled test classes", e);
        }
    }

    /// Returns the sample input, `samples/input.json`.
    ///
    /// @throws UncheckedIOException if the file cannot be read
    static Json input() {
        try {
            return Json.parse(Files.readString(root().resolve(SAMPLES).resolve("input.json")));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// Returns the first block after `marker` in `document`, a file of the project such as
    /// `docs/install.md`, without the two lines of backticks around it.
    ///
    /// @throws IllegalStateException if the document does not contain the marker, or has no block after
    ///                               it
    /// @throws UncheckedIOException  if the document cannot be read
    static String blockAfter(String document, String marker) {
        String fence = "```\n";
        String text;
        try {
            text = Files.readString(root().resolve(document));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        int found = text.indexOf(marker);
        if (found < 0) {
            throw new IllegalStateException(document + " does not contain: " + marker);
        }
        int opening = text.indexOf(fence, found + marker.length());
        if (opening < 0) {
            throw new IllegalStateException(document + " has no block after: " + marker);
        }
        int start = opening + fence.length();
        return text.substring(start, text.indexOf("```", start));
    }
}
