import module java.base;

/// A temporary directory for the files a suite creates. The suite deletes it before it reports.
final class Scratch {

    /// Creates the directory, named `statusline-test-*`, in the system's temporary directory.
    static Path create() throws IOException {
        return Files.createTempDirectory("statusline-test-");
    }

    /// Deletes a directory and everything in it.
    static void delete(Path directory) throws IOException {
        try (var walk = Files.walk(directory)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
