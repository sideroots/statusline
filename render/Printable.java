/// Makes text from the input safe to print in a terminal. An exception's message is such text too,
/// since it can quote the input.
final class Printable {

    /// Replaces the control characters in `text` (U+0000 to U+001F and U+007F to U+009F) with spaces. A
    /// terminal takes some of them for commands, so text that keeps them could send it an
    /// escape sequence.
    static String sanitize(String text) {
        var clean = new StringBuilder();
        text.codePoints().forEach(point -> clean.appendCodePoint(Character.isISOControl(point) ? ' ' : point));
        return clean.toString();
    }
}
