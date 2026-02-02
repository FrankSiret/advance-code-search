package com.franksiret.search;

import java.util.List;

public record SearchResult(
        String path,
        String filename,
        String extension,
        float score,
        String content,
        List<MatchedLine> matchedLines
) {
    public record MatchedLine(int lineNumber, String line, int matchStart, int matchEnd) {}
}
