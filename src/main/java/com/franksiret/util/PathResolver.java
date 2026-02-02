package com.franksiret.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class PathResolver {

    public record ResolvedPath(Path absolutePath, boolean isDirectory, boolean isFile) {}

    public static ResolvedPath resolve(String pathStr) throws IOException {
        Path path = Path.of(pathStr).toAbsolutePath().normalize();

        if (!Files.exists(path)) {
            throw new IOException("Path does not exist: " + path);
        }

        boolean isDir = Files.isDirectory(path);
        boolean isFile = Files.isRegularFile(path);

        if (!isDir && !isFile) {
            throw new IOException("Path is neither a file nor directory: " + path);
        }

        return new ResolvedPath(path, isDir, isFile);
    }

    public static boolean isUnsafePath(Path path, boolean forceAllowed) {
        if (forceAllowed) {
            return false;
        }

        Path normalized = path.toAbsolutePath().normalize();
        String pathStr = normalized.toString();

        // Check for root paths
        Path root = normalized.getRoot();
        if (normalized.equals(root)) {
            return true;
        }

        // Check for home directory
        String userHome = System.getProperty("user.home");
        return userHome != null && pathStr.equals(Path.of(userHome)
                .toAbsolutePath()
                .normalize()
                .toString());
    }

    public static String getExtension(Path path) {
        String fileName = path.getFileName().toString();
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot > 0 && lastDot < fileName.length() - 1) {
            return "." + fileName.substring(lastDot + 1).toLowerCase();
        }
        return "";
    }

    public static String getFilename(Path path) {
        return path.getFileName().toString();
    }

    public static String getPathPrefix(Path path) {
        Path parent = path.getParent();
        return parent != null ? parent.toString() : "";
    }
}
