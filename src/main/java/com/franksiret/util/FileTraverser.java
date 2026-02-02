package com.franksiret.util;

import com.franksiret.config.Config;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class FileTraverser {

    private final Config config;

    public FileTraverser() {
        this.config = Config.getInstance();
    }

    public List<Path> traverse(Path root) throws IOException {
        List<Path> files = new ArrayList<>();
        traverse(root, files::add);
        return files;
    }

    public void traverse(Path root, Consumer<Path> fileConsumer) throws IOException {
        if (Files.isRegularFile(root)) {
            if (shouldIndex(root)) {
                fileConsumer.accept(root);
            }
            return;
        }

        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                String dirName = dir.getFileName() != null ? dir.getFileName().toString() : "";
                if (config.isExcludedDir(dirName)) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (shouldIndex(file)) {
                    fileConsumer.accept(file);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                System.err.println("Warning: Could not access " + file + ": " + exc.getMessage());
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private boolean shouldIndex(Path file) {
        try {
            // Check extension
            String ext = PathResolver.getExtension(file);
            if (!ext.isEmpty() && config.isExcludedExtension(ext)) {
                return false;
            }

            // Check file size
            long size = Files.size(file);
            if (size > config.getMaxFileSizeBytes()) {
                return false;
            }

            // Check if binary
            return !isBinaryFile(file);
        } catch (IOException e) {
            return false;
        }
    }

    private boolean isBinaryFile(Path file) {
        try {
            byte[] bytes = Files.readAllBytes(file);
            int checkLength = Math.min(bytes.length, 8000);

            int nullCount = 0;
            for (int i = 0; i < checkLength; i++) {
                byte b = bytes[i];
                // Check for null bytes (common in binary files)
                if (b == 0) {
                    nullCount++;
                    if (nullCount > 1) {
                        return true;
                    }
                }
            }
            return false;
        } catch (IOException e) {
            return true; // Assume binary if we can't read
        }
    }

    public int countFiles(Path root) throws IOException {
        int[] count = {0};
        traverse(root, path -> count[0]++);
        return count[0];
    }
}
