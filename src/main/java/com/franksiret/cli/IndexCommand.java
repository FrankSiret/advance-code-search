package com.franksiret.cli;

import com.franksiret.index.LuceneIndexer;
import com.franksiret.util.FileTraverser;
import com.franksiret.util.OutputFormatter;
import com.franksiret.util.PathResolver;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Path;
import java.util.concurrent.Callable;

@Command(
        name = "index",
        description = "Index a directory or file"
)
public class IndexCommand implements Callable<Integer> {

    @Parameters(index = "0", description = "Path to index (file or directory)")
    private String targetPath;

    @Option(names = {"-v", "--verbose"}, description = "Show verbose output")
    private boolean verbose;

    @Option(names = {"--force"}, description = "Force indexing of unsafe paths (root or home directory)")
    private boolean force;

    @Option(names = {"--dry-run"}, description = "Show what would be indexed without actually indexing")
    private boolean dryRun;

    @Option(names = {"--no-color"}, description = "Disable colored output")
    private boolean noColor;

    @Override
    public Integer call() {
        OutputFormatter formatter = new OutputFormatter(!noColor && OutputFormatter.supportsColors());

        try {
            // Resolve and validate path
            PathResolver.ResolvedPath resolved = PathResolver.resolve(targetPath);
            Path absolutePath = resolved.absolutePath();

            // Safety check
            if (PathResolver.isUnsafePath(absolutePath, force)) {
                formatter.printError("Refusing to index unsafe path: " + absolutePath);
                formatter.printInfo("Use --force to override this safety check");
                return 1;
            }

            // Count files to be indexed
            FileTraverser traverser = new FileTraverser();
            int fileCount = traverser.countFiles(absolutePath);

            if (fileCount == 0) {
                formatter.printWarning("No indexable files found in: " + absolutePath);
                return 0;
            }

            // Warn for large file counts
            if (fileCount > 1000) {
                formatter.printWarning("About to index " + fileCount + " files. This may take a while.");
            }

            if (dryRun) {
                formatter.printInfo("Dry run - would index " + fileCount + " file(s) from: " + absolutePath);
                if (verbose) {
                    traverser.traverse(absolutePath, file ->
                            System.out.println("  " + file)
                    );
                }
                return 0;
            }

            // Perform indexing
            formatter.printInfo("Indexing " + fileCount + " file(s) from: " + absolutePath);

            try (LuceneIndexer indexer = new LuceneIndexer()) {
                LuceneIndexer.IndexResult result = indexer.index(absolutePath, verbose);
                formatter.printIndexResult(result.indexed(), result.skipped(), result.errors());
                return result.errors() > 0 ? 1 : 0;
            }

        } catch (Exception e) {
            formatter.printError(e.getMessage());
            if (verbose) {
                e.printStackTrace();
            }
            return 1;
        }
    }
}
