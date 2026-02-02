# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

A CLI-driven code indexing and search tool using Apache Lucene 10.3.2. The tool allows users to manually index folders or files, re-index specific targets, and perform fast searches for text patterns across indexed code.

## Build Commands

```bash
mvn clean compile      # Build project
mvn package            # Build executable JAR (shaded)
mvn test               # Run tests
```

## Run

```bash
java -jar target/advance-code-search-1.0.0.jar <command>
```

## Technology Stack

- Java 21
- Apache Lucene 10.3.2
- picocli (CLI parsing)
- dotenv-java (.env configuration)
- Maven

## Package Structure

- `com.franksiret` - Main entry point
- `com.franksiret.cli` - CLI commands (IndexCommand, ReindexCommand, SearchCommand)
- `com.franksiret.config` - Configuration loading from .env
- `com.franksiret.index` - Lucene indexing (DocumentBuilder, LuceneIndexer)
- `com.franksiret.search` - Search functionality (LuceneSearcher, SearchResult)
- `com.franksiret.util` - Utilities (PathResolver, FileTraverser, OutputFormatter)

## Architecture

```
CLI → Path Resolution → Traversal → Lucene Index
                       → Delete (reindex)
Search → Lucene → Formatter → Console
```

### CLI Commands (Target Interface)

- `indexer index <path>` - Index a directory or file
- `indexer reindex <path>` - Delete and rebuild index for target
- `indexer search "<query>"` - Search indexed content (supports regex with `--regex`)

### Lucene Document Schema

| Field           | Type        | Purpose              |
|-----------------|-------------|----------------------|
| `path`          | StringField | Exact file identity  |
| `path_prefix`   | StringField | Folder-level deletes |
| `filename`      | StringField | Filtering            |
| `extension`     | StringField | Filtering            |
| `content`       | TextField   | Full-text search     |
| `last_modified` | LongPoint   | Incremental indexing |

### Configuration (.env)

```env
LUCENE_INDEX_PATH=./lucene-index
EXCLUDED_DIRS=.git,node_modules,target,dist,.idea,.vscode
EXCLUDED_FILES=.class,.log,.jar
MAX_FILE_SIZE_KB=512
```

### Key Design Principles

- All indexing is explicit via CLI (no auto-indexing, no default roots)
- Index is incremental and target-aware
- Re-indexing is target-scoped: files delete by exact path, directories delete by path_prefix
- UTF-8 encoding with fallback handling
- Binary files and files exceeding MAX_FILE_SIZE_KB are skipped
- Refuses indexing root or home directory without `--force` flag
