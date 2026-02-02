package com.franksiret.index;

import com.franksiret.util.PathResolver;
import org.apache.lucene.document.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class DocumentBuilder {

    public static final String FIELD_PATH = "path";
    public static final String FIELD_PATH_PREFIX = "path_prefix";
    public static final String FIELD_FILENAME = "filename";
    public static final String FIELD_EXTENSION = "extension";
    public static final String FIELD_CONTENT = "content";
    public static final String FIELD_LAST_MODIFIED = "last_modified";

    public Document buildDocument(Path filePath) throws IOException {
        Document doc = new Document();

        String absolutePath = filePath.toAbsolutePath().normalize().toString();
        String pathPrefix = PathResolver.getPathPrefix(filePath.toAbsolutePath().normalize());
        String filename = PathResolver.getFilename(filePath);
        String extension = PathResolver.getExtension(filePath);
        long lastModified = Files.getLastModifiedTime(filePath).toMillis();
        String content = readContent(filePath);

        // StringField for exact matching (stored for retrieval)
        doc.add(new StringField(FIELD_PATH, absolutePath, Field.Store.YES));

        // StringField for prefix-based deletion
        doc.add(new StringField(FIELD_PATH_PREFIX, pathPrefix, Field.Store.YES));

        // StringField for filtering
        doc.add(new StringField(FIELD_FILENAME, filename, Field.Store.YES));
        doc.add(new StringField(FIELD_EXTENSION, extension, Field.Store.YES));

        // TextField for full-text search (stored for snippet extraction)
        doc.add(new TextField(FIELD_CONTENT, content, Field.Store.YES));

        // LongPoint for range queries and incremental indexing
        doc.add(new LongPoint(FIELD_LAST_MODIFIED, lastModified));
        // StoredField to retrieve the value
        doc.add(new StoredField(FIELD_LAST_MODIFIED, lastModified));

        return doc;
    }

    private String readContent(Path filePath) throws IOException {
        try {
            return Files.readString(filePath, StandardCharsets.UTF_8);
        } catch (java.nio.charset.MalformedInputException e) {
            // Fallback: try reading as ISO-8859-1
            try {
                return Files.readString(filePath, StandardCharsets.ISO_8859_1);
            } catch (Exception fallbackEx) {
                // Last resort: read bytes and convert
                byte[] bytes = Files.readAllBytes(filePath);
                return new String(bytes, StandardCharsets.UTF_8);
            }
        }
    }
}
