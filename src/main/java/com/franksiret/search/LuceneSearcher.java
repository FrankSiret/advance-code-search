package com.franksiret.search;

import com.franksiret.config.Config;
import com.franksiret.index.DocumentBuilder;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexReader;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.*;
import org.apache.lucene.store.FSDirectory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LuceneSearcher implements AutoCloseable {

    private final FSDirectory directory;
    private final StandardAnalyzer analyzer;
    private final IndexReader reader;
    private final IndexSearcher searcher;

    public LuceneSearcher() throws IOException {
        Config config = Config.getInstance();
        Path indexPath = config.getIndexPath();
        this.directory = FSDirectory.open(indexPath);
        this.analyzer = new StandardAnalyzer();
        this.reader = DirectoryReader.open(directory);
        this.searcher = new IndexSearcher(reader);
    }

    public List<SearchResult> search(String queryStr, int maxResults) throws IOException, ParseException {
        QueryParser parser = new QueryParser(DocumentBuilder.FIELD_CONTENT, analyzer);
        Query query = parser.parse(queryStr);
        return executeSearch(query, queryStr, maxResults, false);
    }

    public List<SearchResult> searchRegex(String regexPattern, int maxResults) throws IOException {
        // Use RegexpQuery for regex searches
        RegexpQuery query = new RegexpQuery(
                new org.apache.lucene.index.Term(DocumentBuilder.FIELD_CONTENT, regexPattern.toLowerCase())
        );
        return executeSearch(query, regexPattern, maxResults, true);
    }

    public List<SearchResult> searchPhrase(String phrase, int maxResults) throws IOException, ParseException {
        QueryParser parser = new QueryParser(DocumentBuilder.FIELD_CONTENT, analyzer);
        // Wrap in quotes for phrase search
        Query query = parser.parse("\"" + QueryParser.escape(phrase) + "\"");
        return executeSearch(query, phrase, maxResults, false);
    }

    public List<SearchResult> searchWildcard(String pattern, int maxResults) throws IOException {
        WildcardQuery query = new WildcardQuery(
                new org.apache.lucene.index.Term(DocumentBuilder.FIELD_CONTENT, pattern.toLowerCase())
        );
        return executeSearch(query, pattern, maxResults, false);
    }

    private List<SearchResult> executeSearch(Query query, String searchPattern, int maxResults, boolean isRegex) throws IOException {
        TopDocs topDocs = searcher.search(query, maxResults);
        List<SearchResult> results = new ArrayList<>();

        for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
            Document doc = searcher.storedFields().document(scoreDoc.doc);

            String path = doc.get(DocumentBuilder.FIELD_PATH);
            String filename = doc.get(DocumentBuilder.FIELD_FILENAME);
            String extension = doc.get(DocumentBuilder.FIELD_EXTENSION);
            String content = doc.get(DocumentBuilder.FIELD_CONTENT);
            float score = scoreDoc.score;

            List<SearchResult.MatchedLine> matchedLines = findMatchedLines(content, searchPattern, isRegex);

            results.add(new SearchResult(path, filename, extension, score, content, matchedLines));
        }

        return results;
    }

    private List<SearchResult.MatchedLine> findMatchedLines(String content, String searchPattern, boolean isRegex) {
        List<SearchResult.MatchedLine> matchedLines = new ArrayList<>();

        if (content == null || content.isEmpty()) {
            return matchedLines;
        }

        String[] lines = content.split("\n");
        Pattern pattern;

        try {
            if (isRegex) {
                pattern = Pattern.compile(searchPattern, Pattern.CASE_INSENSITIVE);
            } else {
                // Escape for literal matching, but allow wildcards
                String escaped = searchPattern
                        .replace("*", ".*")
                        .replace("?", ".");
                pattern = Pattern.compile(escaped, Pattern.CASE_INSENSITIVE | Pattern.LITERAL);

                // Try simple contains match if regex fails
                pattern = null;
            }
        } catch (Exception e) {
            pattern = null;
        }

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int matchStart = -1;
            int matchEnd = -1;

            if (pattern != null) {
                Matcher matcher = pattern.matcher(line);
                if (matcher.find()) {
                    matchStart = matcher.start();
                    matchEnd = matcher.end();
                }
            } else {
                // Simple case-insensitive contains
                int idx = line.toLowerCase().indexOf(searchPattern.toLowerCase());
                if (idx >= 0) {
                    matchStart = idx;
                    matchEnd = idx + searchPattern.length();
                }
            }

            if (matchStart >= 0) {
                matchedLines.add(new SearchResult.MatchedLine(i + 1, line, matchStart, matchEnd));
            }
        }

        return matchedLines;
    }

    public long getTotalDocuments() throws IOException {
        return reader.numDocs();
    }

    @Override
    public void close() throws IOException {
        reader.close();
        analyzer.close();
        directory.close();
    }
}
