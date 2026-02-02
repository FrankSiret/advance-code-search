# Lucene Code Indexer — Roadmap

## Objective

Build a local, CLI-driven code indexing and search tool using **Apache Lucene**.

The tool allows users to **manually index** folders or individual files, **re-index specific targets**, and perform fast, prettified searches for text patterns across indexed code.

There are **no default indexing roots** — all indexing is explicit and user-controlled.

---

## Core Principles

* Indexing is **manual and explicit** (CLI-driven)
* `.env` controls **behavior**, not execution scope
* Lucene index is **incremental and target-aware**
* Safe by default (no accidental full-disk indexing)
* Language-agnostic (indexes raw text files)

---

## Configuration (.env)

The `.env` file defines runtime behavior and exclusions only.

```env
LUCENE_INDEX_PATH=./lucene-index
EXCLUDED_DIRS=.git,node_modules,target,dist,.idea,.vscode
EXCLUDED_FILES=.class,.log,.jar
MAX_FILE_SIZE_KB=512
```

### Notes

* ❌ No ROOT_PATH
* ✅ All indexing targets are passed via CLI
* Paths are normalized internally (absolute paths)

---

## CLI Interface

The CLI is the **single source of truth** for execution and scope.

### Indexing

Index a directory:

```bash
indexer index ./src
```

Index a single file:

```bash
indexer index ./src/main/java/UserService.java
```

### Re-indexing

Re-index a directory (delete + rebuild):

```bash
indexer reindex ./src
```

Re-index a single file:

```bash
indexer reindex ./src/main/java/UserService.java
```

### Searching

```bash
indexer search "UserService"
indexer search "public static void"
indexer search --regex "get[A-Z].*"
```

---

## Path Resolution & Validation

For every CLI command that accepts a path:

1. Resolve to absolute path
2. Validate existence
3. Determine type:

    * file → index file
    * directory → recursively traverse
4. Apply exclusions dynamically

Invalid or unsafe paths are rejected early.

---

## Directory Traversal

Traversal rules apply only to the **explicitly provided path**:

* Recursive walk for directories
* Skip excluded directories during traversal
* Skip excluded file extensions
* Ignore binary files
* Enforce `MAX_FILE_SIZE_KB`

Lucene never indexes paths outside the requested scope.

---

## Lucene Index Design

### Document Fields

| Field           | Type                 | Purpose              |
| --------------- | -------------------- | -------------------- |
| `path`          | StringField (stored) | Exact file identity  |
| `path_prefix`   | StringField          | Folder-level deletes |
| `filename`      | StringField          | Filtering            |
| `extension`     | StringField          | Filtering            |
| `content`       | TextField            | Full-text search     |
| `last_modified` | LongPoint            | Incremental indexing |

### Analyzer

* Default: `StandardAnalyzer`
* Extensible for code-aware analyzers later

---

## Indexing Engine

For each valid file:

1. Read content as UTF-8 (with fallback handling)
2. Create Lucene `Document`
3. Populate schema fields
4. Write to index via `IndexWriter`

### Behavior

* Errors are isolated per file
* Indexing continues on failure
* Commits are batched for performance

---

## Re-indexing Strategy

Re-indexing is **target-scoped**, not global.

### Re-index a File

1. Delete document where:

   ```
   path == <absolute_file_path>
   ```
2. Re-read file
3. Insert updated document

### Re-index a Directory

1. Delete all documents where:

   ```
   path_prefix startsWith <absolute_directory_path>
   ```
2. Recursively traverse directory
3. Re-index all valid files

Lucene APIs used:

* `IndexWriter.deleteDocuments(Term)`
* `IndexWriter.deleteDocuments(PrefixQuery)`

---

## Search Engine

### Supported Search Types

* Term search
* Phrase search
* Wildcard search
* Regex search
* Raw Lucene query syntax

### Execution

* `IndexSearcher`
* Top-N results
* Optional score display

---

## Console Output (Prettified)

Search results are formatted for readability:

```text
📄 src/service/UserService.java
────────────────────────────
Line 87: public UserService(UserRepository repo) {
          ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
```

Output includes:

* File path
* Line number
* Matched snippet
* ANSI color highlighting (optional)

---

## Safety & Guardrails

* Refuse indexing `/` or home directory without `--force`
* Warn when indexing large file counts
* Confirm destructive re-index operations

---

## Optional Enhancements

### Incremental Re-indexing

* Skip unchanged files using `last_modified`

### Dry Run Mode

```bash
indexer index ./src --dry-run
```

### Ignore File

* `.luceneignore` (gitignore-style rules)

### Output Modes

* JSON output
* File-only summary

---

## Final Architecture Summary

```text
CLI → Path Resolution → Traversal → Lucene Index
                       → Delete (reindex)
Search → Lucene → Formatter → Console
```

Explicit. Safe. Fast. Extensible.
