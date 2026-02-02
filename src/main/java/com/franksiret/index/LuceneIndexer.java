package com.franksiret.index;

import com.franksiret.config.Config;
import com.franksiret.util.FileTraverser;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.*;
import org.apache.lucene.search.*;
import org.apache.lucene.store.FSDirectory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class LuceneIndexer implements AutoCloseable {

    private final Config config;
    private final FSDirectory directory;
    private final StandardAnalyzer analyzer;
    private final IndexWriter writer;
    private final DocumentBuilder documentBuilder;
    private final FileTraverser fileTraverser;

    public LuceneIndexer() throws IOException {
        this.config = Config.getInstance();
        Path indexPath = config.getIndexPath();
        Files.createDirectories(indexPath);

        this.directory = FSDirectory.open(indexPath);
        this.analyzer = new StandardAnalyzer();
        IndexWriterConfig writerConfig = new IndexWriterConfig(analyzer);
        writerConfig.setOpenMode(IndexWriterConfig.OpenMode.CREATE_OR_APPEND);
        this.writer = new IndexWriter(directory, writerConfig);
        this.documentBuilder = new DocumentBuilder();
        this.fileTraverser = new FileTraverser();
    }

    public IndexResult index(Path targetPath, boolean verbose) throws IOException {
        int indexed = 0;
        int skipped = 0;
        int errors = 0;

        List<Path> files = fileTraverser.traverse(targetPath);

        for (Path file : files) {
            try {
                // Check if file already exists in index
                if (isFileIndexed(file)) {
                    if (verbose) {
                        System.out.println("Skipping (already indexed): " + file);
                    }
                    skipped++;
                    continue;
                }

                Document doc = documentBuilder.buildDocument(file);
                writer.addDocument(doc);
                indexed++;

                if (verbose) {
                    System.out.println("Indexed: " + file);
                }
            } catch (Exception e) {
                errors++;
                System.err.println("Error indexing " + file + ": " + e.getMessage());
            }
        }

        writer.commit();
        return new IndexResult(indexed, skipped, errors);
    }

    public IndexResult reindex(Path targetPath, boolean verbose) throws IOException {
        // Delete existing documents
        int deleted = deleteByPath(targetPath);
        if (verbose && deleted > 0) {
            System.out.println("Deleted " + deleted + " existing document(s)");
        }

        // Re-index
        int indexed = 0;
        int errors = 0;

        List<Path> files = fileTraverser.traverse(targetPath);

        for (Path file : files) {
            try {
                Document doc = documentBuilder.buildDocument(file);
                writer.addDocument(doc);
                indexed++;

                if (verbose) {
                    System.out.println("Indexed: " + file);
                }
            } catch (Exception e) {
                errors++;
                System.err.println("Error indexing " + file + ": " + e.getMessage());
            }
        }

        writer.commit();
        return new IndexResult(indexed, 0, errors);
    }

    private int deleteByPath(Path targetPath) throws IOException {
        Path absolutePath = targetPath.toAbsolutePath()
                .normalize();

        if (Files.isRegularFile(targetPath)) {
            // Delete exact file
            Term term = new Term(DocumentBuilder.FIELD_PATH, absolutePath.toString());
            long deleted = writer.deleteDocuments(term);
            return (int) deleted;
        } else {
            // Delete all files under this directory using prefix query
            String pathPrefix = absolutePath.toString();

            // Use a BooleanQuery to match paths that start with the prefix
            BooleanQuery.Builder queryBuilder = new BooleanQuery.Builder();

            // Match exact path prefix or path prefix followed by separator
            queryBuilder.add(new TermQuery(new Term(DocumentBuilder.FIELD_PATH_PREFIX, pathPrefix)),
                    BooleanClause.Occur.SHOULD);

            // Also delete files directly in this directory
            queryBuilder.add(new PrefixQuery(new Term(DocumentBuilder.FIELD_PATH, pathPrefix)),
                    BooleanClause.Occur.SHOULD);

            long deleted = writer.deleteDocuments(queryBuilder.build());
            return (int) deleted;
        }
    }

    private boolean isFileIndexed(Path file) throws IOException {
        Path absolutePath = file.toAbsolutePath()
                .normalize();

        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            Term term = new Term(DocumentBuilder.FIELD_PATH, absolutePath.toString());
            Query query = new TermQuery(term);
            TopDocs results = searcher.search(query, 1);
            return results.totalHits.value() > 0;
        } catch (IndexNotFoundException e) {
            return false;
        }
    }

    @Override
    public void close() throws IOException {
        writer.close();
        analyzer.close();
        directory.close();
    }

    public record IndexResult(int indexed,
                              int skipped,
                              int errors) {}
}
