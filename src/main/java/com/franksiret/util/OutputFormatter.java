package com.franksiret.util;

import com.franksiret.search.SearchResult;

import java.util.List;

public class OutputFormatter {

    // ANSI color codes
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String DIM = "\u001B[2m";
    private static final String CYAN = "\u001B[36m";
    private static final String YELLOW = "\u001B[33m";
    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String MAGENTA = "\u001B[35m";

    private final boolean useColors;

    public OutputFormatter(boolean useColors) {
        this.useColors = useColors;
    }

    public void printSearchResults(List<SearchResult> results, boolean showScore, int contextLines) {
        if (results.isEmpty()) {
            System.out.println(color("No results found.", YELLOW));
            return;
        }

        System.out.println(color("Found " + results.size() + " result(s)", GREEN + BOLD));
        System.out.println();

        for (SearchResult result : results) {
            printResult(result, showScore, contextLines);
        }
    }

    private void printResult(SearchResult result, boolean showScore, int contextLines) {
        // File header
        StringBuilder header = new StringBuilder();
        header.append(color("📄 ", ""));
        header.append(color(result.path(), CYAN + BOLD));
        if (showScore) {
            header.append(color(" (score: " + String.format("%.2f", result.score()) + ")", DIM));
        }
        System.out.println(header);

        // Separator
        System.out.println(color("─".repeat(Math.min(result.path().length() + 10, 80)), DIM));

        // Matched lines
        List<SearchResult.MatchedLine> matchedLines = result.matchedLines();
        String[] contentLines = result.content() != null ? result.content().split("\n") : new String[0];

        if (matchedLines.isEmpty()) {
            System.out.println(color("  (match in content, no specific line found)", DIM));
        } else {
            // Limit displayed matches
            int maxMatches = 10;
            int displayed = 0;

            for (SearchResult.MatchedLine match : matchedLines) {
                if (displayed >= maxMatches) {
                    int remaining = matchedLines.size() - maxMatches;
                    System.out.println(color("  ... and " + remaining + " more match(es)", DIM));
                    break;
                }

                // Print context lines before
                if (contextLines > 0) {
                    for (int i = Math.max(0, match.lineNumber() - 1 - contextLines);
                         i < match.lineNumber() - 1 && i < contentLines.length; i++) {
                        printLine(i + 1, contentLines[i], -1, -1);
                    }
                }

                // Print matched line with highlighting
                printLine(match.lineNumber(), match.line(), match.matchStart(), match.matchEnd());

                // Print context lines after
                if (contextLines > 0) {
                    for (int i = match.lineNumber();
                         i < Math.min(contentLines.length, match.lineNumber() + contextLines); i++) {
                        printLine(i + 1, contentLines[i], -1, -1);
                    }
                }

                displayed++;
            }
        }

        System.out.println();
    }

    private void printLine(int lineNumber, String line, int matchStart, int matchEnd) {
        String lineNum = String.format("%6d", lineNumber);
        StringBuilder sb = new StringBuilder();

        sb.append(color(lineNum, DIM));
        sb.append(color(" │ ", DIM));

        if (matchStart >= 0 && matchEnd > matchStart && matchEnd <= line.length()) {
            // Highlight the match
            sb.append(line, 0, matchStart);
            sb.append(color(line.substring(matchStart, matchEnd), RED + BOLD));
            sb.append(line.substring(matchEnd));
        } else {
            sb.append(line);
        }

        System.out.println(sb);
    }

    public void printIndexResult(int indexed, int skipped, int errors) {
        System.out.println();
        System.out.println(color("Indexing complete:", GREEN + BOLD));
        System.out.println("  " + color("Indexed: ", CYAN) + indexed + " file(s)");
        if (skipped > 0) {
            System.out.println("  " + color("Skipped: ", YELLOW) + skipped + " file(s) (already indexed)");
        }
        if (errors > 0) {
            System.out.println("  " + color("Errors:  ", RED) + errors + " file(s)");
        }
    }

    public void printReindexResult(int indexed, int errors) {
        System.out.println();
        System.out.println(color("Re-indexing complete:", GREEN + BOLD));
        System.out.println("  " + color("Indexed: ", CYAN) + indexed + " file(s)");
        if (errors > 0) {
            System.out.println("  " + color("Errors:  ", RED) + errors + " file(s)");
        }
    }

    public void printWarning(String message) {
        System.out.println(color("⚠ Warning: " + message, YELLOW));
    }

    public void printError(String message) {
        System.err.println(color("✖ Error: " + message, RED));
    }

    public void printInfo(String message) {
        System.out.println(color("ℹ " + message, CYAN));
    }

    private String color(String text, String colorCode) {
        if (!useColors || colorCode.isEmpty()) {
            return text;
        }
        return colorCode + text + RESET;
    }

    public static boolean supportsColors() {
        // Check if we're in a terminal that supports colors
        String term = System.getenv("TERM");
        if (term != null && (term.contains("xterm") || term.contains("color") || term.contains("256"))) {
            return true;
        }

        // Check for Windows Terminal, ConEmu, etc.
        String conEmuAnsi = System.getenv("ConEmuANSI");
        if ("ON".equalsIgnoreCase(conEmuAnsi)) {
            return true;
        }

        // Check for ANSICON
        if (System.getenv("ANSICON") != null) {
            return true;
        }

        // Windows 10+ supports ANSI by default in Windows Terminal
        String osName = System.getProperty("os.name", "").toLowerCase();
        if (osName.contains("windows")) {
            // Modern Windows terminals support ANSI
            return true;
        }

        // Unix-like systems generally support colors
        return !osName.contains("windows");
    }
}
