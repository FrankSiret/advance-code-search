package com.franksiret.config;

import io.github.cdimascio.dotenv.Dotenv;
import io.github.cdimascio.dotenv.DotenvBuilder;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

public class Config {

    private static Config instance;

    private final Path indexPath;
    private final Set<String> excludedDirs;
    private final Set<String> excludedExtensions;
    private final long maxFileSizeBytes;

    private Config() {
        Dotenv dotenv = new DotenvBuilder()
                .ignoreIfMissing()
                .load();

        this.indexPath = Paths.get(
                dotenv.get("LUCENE_INDEX_PATH", "./lucene-index")
        ).toAbsolutePath();

        this.excludedDirs = parseSet(
                dotenv.get("EXCLUDED_DIRS", ".git,node_modules,target,dist,.idea,.vscode")
        );

        this.excludedExtensions = parseSet(
                dotenv.get("EXCLUDED_FILES", ".class,.log,.jar")
        );

        int maxSizeKb = Integer.parseInt(
                dotenv.get("MAX_FILE_SIZE_KB", "512")
        );
        this.maxFileSizeBytes = maxSizeKb * 1024L;
    }

    public static synchronized Config getInstance() {
        if (instance == null) {
            instance = new Config();
        }
        return instance;
    }

    private Set<String> parseSet(String value) {
        if (value == null || value.isBlank()) {
            return Collections.emptySet();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    public Path getIndexPath() {
        return indexPath;
    }

    public Set<String> getExcludedDirs() {
        return excludedDirs;
    }

    public Set<String> getExcludedExtensions() {
        return excludedExtensions;
    }

    public long getMaxFileSizeBytes() {
        return maxFileSizeBytes;
    }

    public boolean isExcludedDir(String dirName) {
        return excludedDirs.contains(dirName);
    }

    public boolean isExcludedExtension(String extension) {
        return excludedExtensions.contains(extension);
    }
}
