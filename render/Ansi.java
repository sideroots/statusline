/// The ANSI escape sequences for the colors and styles the status line uses.
final class Ansi {

    private static final String CSI = "\u001B[";

    static final String GREEN = CSI + "32m";
    static final String YELLOW = CSI + "33m";
    static final String RED = CSI + "31m";
    static final String DIM = CSI + "2m";
    static final String RESET = CSI + "0m";

    /// Returns `text` between the sequence `sgr` and [#RESET], which ends every color and style.
    static String paint(String sgr, String text) {
        return sgr + text + RESET;
    }
}
