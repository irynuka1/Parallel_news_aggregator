# Sources

Java sources of the aggregator. See the root [README](../README.md) for the pipeline description.

| Class | Responsibility |
|-------|----------------|
| `Main` | Starts the fixed thread pool and runs the barrier-synchronized pipeline |
| `Configurator` | Loads input file lists, languages, categories and stop words |
| `Article` | Article data model |
| `ArticleData` | Shared counters, global maps and work-distribution indices |
| `ProcessLogic` | Reading, deduplication, statistics, sorting helpers |
| `Output` | Writes category, language, keyword, article and report files |
