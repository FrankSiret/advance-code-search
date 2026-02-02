package com.franksiret.cli;

import com.franksiret.search.LuceneSearcher;
import com.franksiret.search.SearchResult;
import com.franksiret.util.OutputFormatter;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.util.List;
import java.util.concurrent.Callable;

@Command(
        name = "search",
        description = "Search indexed content"
)
public class SearchCommand implements Callable<Integer> {

    @Parameters(index = "0", description = "Search query or pattern")
    private String query;

    @Option(names = {"-r", "--regex"}, description = "Treat query as a regular expression")
    private boolean regex;

    @Option(names = {"-p", "--phrase"}, description = "Search for exact phrase")
    private boolean phrase;

    @Option(names = {"-w", "--wildcard"}, description = "Enable wildcard matching (* and ?)")
    private boolean wildcard;

    @Option(names = {"-n", "--max-results"}, description = "Maximum number of results (default: 20)", defaultValue = "20")
    private int maxResults;

    @Option(names = {"-s", "--score"}, description = "Show relevance scores")
    private boolean showScore;

    @Option(names = {"-c", "--context"}, description = "Number of context lines to show around matches (default: 0)", defaultValue = "0")
    private int contextLines;

    @Option(names = {"--files-only"}, description = "Show only file paths, not matched lines")
    private boolean filesOnly;

    @Option(names = {"--no-color"}, description = "Disable colored output")
    private boolean noColor;

    @Override
    public Integer call() {
        OutputFormatter formatter = new OutputFormatter(!noColor && OutputFormatter.supportsColors());

        try (LuceneSearcher searcher = new LuceneSearcher()) {
            List<SearchResult> results;

            // Execute appropriate search type
            if (regex) {
                formatter.printInfo("Regex search: " + query);
                results = searcher.searchRegex(query, maxResults);
            } else if (phrase) {
                formatter.printInfo("Phrase search: \"" + query + "\"");
                results = searcher.searchPhrase(query, maxResults);
            } else if (wildcard) {
                formatter.printInfo("Wildcard search: " + query);
                results = searcher.searchWildcard(query, maxResults);
            } else {
                results = searcher.search(query, maxResults);
            }

            // Output results
            if (filesOnly) {
                printFilesOnly(results, formatter);
            } else {
                formatter.printSearchResults(results, showScore, contextLines);
            }

            return results.isEmpty() ? 1 : 0;

        } catch (org.apache.lucene.index.IndexNotFoundException e) {
            formatter.printError("Index not found. Please run 'indexer index <path>' first.");
            return 1;
        } catch (Exception e) {
            formatter.printError(e.getMessage());
            return 1;
        }
    }

    private void printFilesOnly(List<SearchResult> results, OutputFormatter formatter) {
        if (results.isEmpty()) {
            System.out.println("No results found.");
            return;
        }

        for (SearchResult result : results) {
            System.out.println(result.path());
        }
    }
}
