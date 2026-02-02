package com.franksiret;

import com.franksiret.cli.IndexCommand;
import com.franksiret.cli.ReindexCommand;
import com.franksiret.cli.SearchCommand;
import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(
        name = "indexer",
        description = "CLI-driven code indexing and search tool using Apache Lucene",
        version = "1.0.0",
        mixinStandardHelpOptions = true,
        subcommands = {
                IndexCommand.class,
                ReindexCommand.class,
                SearchCommand.class
        }
)
public class Main implements Runnable {

    @Override
    public void run() {
        // When run without subcommand, show help
        CommandLine.usage(this, System.out);
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new Main()).execute(args);
        System.exit(exitCode);
    }
}
