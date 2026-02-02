package com.franksiret.cli;

import com.franksiret.index.LuceneIndexer;
import com.franksiret.util.FileTraverser;
import com.franksiret.util.OutputFormatter;
import com.franksiret.util.PathResolver;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Path;
import java.util.Scanner;
import java.util.concurrent.Callable;

@Command(
        name = "reindex",
        description = "Re-index a directory or file (delete existing and rebuild)"
)
public class ReindexCommand implements Callable<Integer> {

    @Parameters(index = "0", description = "Path to re-index (file or directory)")
    private String targetPath;

    @Option(names = {"-v", "--verbose"}, description = "Show verbose output")
    private boolean verbose;

    @Option(names = {"--force"}, description = "Force re-indexing without confirmation")
    private boolean force;

    @Option(names = {"-y", "--yes"}, description = "Automatically answer yes to confirmation prompts")
    private boolean yes;

    @Option(names = {"--no-color"}, description = "Disable colored output")
    private boolean noColor;

    @Override
    public Integer call() {
        OutputFormatter formatter = new OutputFormatter(!noColor && OutputFormatter.supportsColors());

        try {
            // Resolve and validate path
            PathResolver.ResolvedPath resolved = PathResolver.resolve(targetPath);
            Path absolutePath = resolved.absolutePath();

            // Safety check for unsafe paths
            if (PathResolver.isUnsafePath(absolutePath, force)) {
                formatter.printError("Refusing to re-index unsafe path: " + absolutePath);
                formatter.printInfo("Use --force to override this safety check");
                return 1;
            }

            // Count files
            FileTraverser traverser = new FileTraverser();
            int fileCount = traverser.countFiles(absolutePath);

            if (fileCount == 0) {
                formatter.printWarning("No indexable files found in: " + absolutePath);
                return 0;
            }

            // Confirmation prompt for destructive operation
            if (!yes && !force) {
                formatter.printWarning("This will delete and rebuild the index for: " + absolutePath);
                formatter.printInfo("Files to re-index: " + fileCount);
                System.out.print("Continue? [y/N] ");

                Scanner scanner = new Scanner(System.in);
                String response = scanner.nextLine().trim().toLowerCase();

                if (!response.equals("y") && !response.equals("yes")) {
                    formatter.printInfo("Aborted.");
                    return 0;
                }
            }

            // Perform re-indexing
            formatter.printInfo("Re-indexing " + fileCount + " file(s) from: " + absolutePath);

            try (LuceneIndexer indexer = new LuceneIndexer()) {
                LuceneIndexer.IndexResult result = indexer.reindex(absolutePath, verbose);
                formatter.printReindexResult(result.indexed(), result.errors());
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
