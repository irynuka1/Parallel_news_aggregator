# Parallel News Aggregator

A multithreaded Java application that ingests a large set of JSON news articles, removes duplicates, classifies the remaining articles by category and language, and produces aggregated statistics and reports.

Developed for the *Parallel and Distributed Algorithms* course (Assignment #1), using articles from the [Webz.io Free News Datasets](https://github.com/Webhose/free-news-datasets).

## Features

- Reads many JSON article files in parallel (Jackson).
- Drops every article whose `uuid` **or** `title` appears more than once.
- Groups article UUIDs by category and by language.
- Counts English keywords (stop words excluded), authors, languages and categories.
- Generates a global chronological article list and a summary report.
- Uses a fixed pool of threads, created once at startup.

## Project structure

```
.
├── src/        # Java sources
│   ├── Main.java            # Entry point, thread creation and pipeline stages
│   ├── Configurator.java    # Reads input lists (files, languages, categories, stop words)
│   ├── Article.java         # Article model (Jackson-mapped)
│   ├── ArticleData.java     # Shared state: counters, global maps, work indices
│   ├── ProcessLogic.java    # Parsing, deduplication and statistics
│   └── Output.java          # Output file writers
├── libs/       # Jackson dependencies (annotations, core, databind 2.17.0)
├── docs/       # Assignment statement and implementation report (PDF)
├── Makefile
└── README.md
```

## Requirements

- JDK 21+ (developed and tested with OpenJDK 25)
- GNU Make

## Build and run

```bash
make build
make run THREADS=4 ARTICLES=path/to/articles.txt INPUTS=path/to/inputs.txt
make clean
```

Equivalent direct invocation:

```bash
java -cp "build:libs/*" Main <num_threads> <articles_file> <inputs_file>
```

Results are written to the `output/` directory.

### Input format

| File | Content |
|------|---------|
| `articles_file` | First line `N`, followed by `N` relative paths to JSON article files |
| `inputs_file` | `3`, followed by paths to `languages.txt`, `categories.txt` and `english_linking_words.txt` |

Each auxiliary file starts with its line count, followed by one entry per line.

### Output files

| File | Content |
|------|---------|
| `<Category>.txt` | UUIDs of articles in that category, sorted (commas removed, spaces replaced by `_`) |
| `<language>.txt` | UUIDs of articles in that language, sorted |
| `all_articles.txt` | `<uuid> <published>` lines, newest first (ties broken by UUID) |
| `keywords_count.txt` | English keywords with the number of articles containing them |
| `reports.txt` | Duplicates found, unique articles, best author, top language, top category, most recent article, top keyword |

## How it works

All threads run the same pipeline and synchronize on a `CyclicBarrier` between stages:

| # | Stage | Parallelism |
|---|-------|-------------|
| 1 | Read and parse JSON files | Dynamic chunks of files, per-thread buffers |
| 2 | Merge per-thread buffers | Thread 0 |
| 3 | Count `uuid` / `title` occurrences | Dynamic chunks, local maps merged into global ones |
| 4 | Filter duplicates and compute statistics | Dynamic chunks, local maps merged into global ones |
| 5 | Merge valid articles and sort by UUID | Thread 0 |
| 6 | Write category and language files | One file per task, dynamically assigned |
| 7 | Write `all_articles.txt`, `keywords_count.txt`, `reports.txt` | Thread 0 |

**Design choices**

- **Dynamic load balancing:** work chunks are claimed through shared `AtomicInteger` indices instead of static partitioning.
- **Local aggregation:** each thread accumulates results in local structures and merges them into `ConcurrentHashMap`s once, reducing contention.
- **Barriers:** guarantee that each stage sees the complete results of the previous one.

## Performance

Measured on the largest test set (AMD Ryzen 5 4600H, 16 GB RAM, WSL2, OpenJDK 25), average of 3 runs:

| Threads | Time (s) | Speedup | Efficiency |
|--------:|---------:|--------:|-----------:|
| 1 | 15.97 | 1.00x | 100% |
| 2 | 9.22 | 1.73x | 86.5% |
| 4 | 6.49 | 2.46x | 61.5% |
| 6 | 5.60 | 2.85x | 47.5% |
| 7 | 5.40 | 2.95x | 42.2% |
| 8 | 5.57 | 2.86x | 35.8% |

Speedup plateaus below 3x because of sequential stages (sorting and writing `all_articles.txt`), barrier wait times and disk I/O for the many small output files.
