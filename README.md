# Advance Code Search

A CLI-driven code indexing and search tool using **Apache Lucene**. Index your codebase and perform fast, full-text searches with support for term, phrase, wildcard, and regex patterns.

## Features

- **Manual, explicit indexing** — No auto-indexing; you control what gets indexed
- **Incremental indexing** — Only new files are added; use `reindex` to update
- **Multiple search modes** — Term, phrase, wildcard, and regex searches
- **Prettified output** — ANSI-colored results with line numbers and match highlighting
- **Configurable exclusions** — Skip directories, file types, and large files via `.env`
- **Safety guardrails** — Refuses to index root or home directory without `--force`

## Requirements

- Java 21+
- Maven 3.6+

## Installation

```bash
# Clone the repository
git clone https://github.com/franksiret/advance-code-search.git
cd advance-code-search

# Build the project
mvn package

# (Optional) Create an alias
alias indexer="java -jar $(pwd)/target/advance-code-search-1.0.0.jar"
```

## Usage

### Index a directory or file

```bash
java -jar target/advance-code-search-1.0.0.jar index ./src
java -jar target/advance-code-search-1.0.0.jar index ./src/main/java/MyClass.java
```

Options:
- `-v, --verbose` — Show verbose output
- `--force` — Force indexing of unsafe paths (root or home directory)
- `--dry-run` — Show what would be indexed without indexing

### Re-index (delete and rebuild)

```bash
java -jar target/advance-code-search-1.0.0.jar reindex ./src
```

Options:
- `-v, --verbose` — Show verbose output
- `-y, --yes` — Skip confirmation prompt
- `--force` — Force re-indexing without confirmation

### Search

```bash
# Basic term search
java -jar target/advance-code-search-1.0.0.jar search "UserService"

# Phrase search (exact match)
java -jar target/advance-code-search-1.0.0.jar search -p "public static void"

# Wildcard search (* and ?)
java -jar target/advance-code-search-1.0.0.jar search -w "get*User"

# Regex search
java -jar target/advance-code-search-1.0.0.jar search -r "get[A-Z].*"
```

Options:
- `-r, --regex` — Treat query as a regular expression
- `-p, --phrase` — Search for exact phrase
- `-w, --wildcard` — Enable wildcard matching (`*` and `?`)
- `-n, --max-results <N>` — Maximum number of results (default: 20)
- `-s, --score` — Show relevance scores
- `-c, --context <N>` — Number of context lines around matches
- `--files-only` — Show only file paths, not matched lines
- `--no-color` — Disable colored output

## Configuration

Create a `.env` file in your working directory (see `.env.example`):

```env
# Path where the Lucene index will be stored
LUCENE_INDEX_PATH=./lucene-index

# Directories to exclude from indexing (comma-separated)
EXCLUDED_DIRS=.git,node_modules,target,dist,.idea,.vscode

# File extensions to exclude (comma-separated, include the dot)
EXCLUDED_FILES=.class,.log,.jar

# Maximum file size in KB (larger files are skipped)
MAX_FILE_SIZE_KB=512
```

## Lucene Index Schema

| Field           | Type        | Purpose                    |
|-----------------|-------------|----------------------------|
| `path`          | StringField | Exact file identity        |
| `path_prefix`   | StringField | Folder-level operations    |
| `filename`      | StringField | Filtering by filename      |
| `extension`     | StringField | Filtering by extension     |
| `content`       | TextField   | Full-text search           |
| `last_modified` | LongPoint   | Incremental indexing       |

## Architecture

```
CLI → Path Resolution → Traversal → Lucene Index
                       → Delete (reindex)
Search → Lucene → Formatter → Console
```

## License

MIT
