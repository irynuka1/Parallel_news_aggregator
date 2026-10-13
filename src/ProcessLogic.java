import com.fasterxml.jackson.core.type.TypeReference;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ProcessLogic class handling the core processing logic
 * Includes output helper methods
 */
public class ProcessLogic {
    private final ArticleData data;
    private final Configurator config;
    private final int numThreads;

    // Patterns for keyword processing
    private static final Pattern NON_ALPHA = Pattern.compile("[^a-z]");
    private static final Pattern SPLIT = Pattern.compile(" ");

    private final List<List<Article>> threadRawArticles;
    private final List<Article> allRawArticles;
    private final List<List<Article>> threadValidArticles;

    /**
     * Constructor
     * @param data - ArticleData instance
     * @param config - Configurator instance
     * @param numThreads - Number of threads
     */
    public ProcessLogic(ArticleData data, Configurator config, int numThreads) {
        this.data = data;
        this.config = config;
        this.numThreads = numThreads;

        this.threadRawArticles = new ArrayList<>(numThreads);
        this.threadValidArticles = new ArrayList<>(numThreads);
        for (int i = 0; i < numThreads; i++) {
            this.threadRawArticles.add(new ArrayList<>());
            this.threadValidArticles.add(new ArrayList<>());
        }

        this.allRawArticles = new ArrayList<>();
    }

    /**
     * Read JSON files in parallel
     * @param threadId - ID of the current thread
     */
    public void readJsonFiles(int threadId) {
        int totalFiles = config.getJsonFiles().size();
        int chunkSize = totalFiles / numThreads;

        List<Article> buffer = threadRawArticles.get(threadId);

        while (true) {
            int start = data.getFileIdx().getAndAdd(chunkSize);
            if (start >= totalFiles)
                break;
            int end = Math.min(start + chunkSize, totalFiles);

            for (int i = start; i < end; i++) {
                try {
                    List<Article> articles = data.getObjectMapper().readValue(
                            config.getJsonFiles().get(i), new TypeReference<>() {});

                    buffer.addAll(articles);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Merge all thread buffers into a single list
     */
    public void mergeArticles() {
        for (List<Article> buffer : threadRawArticles) {
            allRawArticles.addAll(buffer);
        }
    }

    /**
     * Count UUIDs and Titles in parallel
     */
    public void countDuplicates() {
        int totalSize = allRawArticles.size();
        int chunkSize = totalSize / numThreads;

        // Process local then merge to global
        Map<String, Integer> localUuidCounts = new HashMap<>();
        Map<String, Integer> localTitleCounts = new HashMap<>();

        while (true) {
            int start = data.getCounterIdx().getAndAdd(chunkSize);
            if (start >= totalSize)
                break;
            int end = Math.min(start + chunkSize, totalSize);

            for (int i = start; i < end; i++) {
                Article article = allRawArticles.get(i);
                localUuidCounts.merge(article.getUuid(), 1, Integer::sum);
                localTitleCounts.merge(article.getTitle(), 1, Integer::sum);
            }
        }

        // Merge to global
        localUuidCounts.forEach((key, val) -> data.getUuids().merge(key, val, Integer::sum));
        localTitleCounts.forEach((key, val) -> data.getTitles().merge(key, val, Integer::sum));
    }

    /**
     * Process articles to filter duplicates and gather stats in parallel
     * @param threadId - ID of the current thread
     */
    public void processArticles(int threadId) {
        int totalSize = allRawArticles.size();
        int chunkSize = totalSize / numThreads;

        List<Article> buffer = threadValidArticles.get(threadId);

        // Process local then merge to global
        Map<String, Integer> localKeywords = new HashMap<>();
        Map<String, Integer> localAuthors = new HashMap<>();
        Map<String, Integer> localLanguages = new HashMap<>();
        Map<String, Integer> localCategories = new HashMap<>();

        // Allocate matcher once per thread
        Matcher matcher = NON_ALPHA.matcher("");

        while (true) {
            int start = data.getProcessIdx().getAndAdd(chunkSize);
            if (start >= totalSize)
                break;
            int end = Math.min(start + chunkSize, totalSize);

            for (int i = start; i < end; i++) {
                Article article = allRawArticles.get(i);
                boolean isDuplicate = (data.getUuids().get(article.getUuid()) > 1) ||
                                      (data.getTitles().get(article.getTitle()) > 1);

                if (!isDuplicate) {
                    buffer.add(article);

                    // Stats
                    if ("english".equals(article.getLanguage())) {
                        processKeywords(article, matcher, localKeywords);
                    }
                    if (article.getAuthor() != null) {
                        localAuthors.merge(article.getAuthor(), 1, Integer::sum);
                    }
                    if (article.getLanguage() != null) {
                        localLanguages.merge(article.getLanguage(), 1, Integer::sum);
                    }
                    if (article.getCategories() != null) {
                        Set<String> categories = new HashSet<>(article.getCategories());
                        for (String category : categories) {
                            localCategories.merge(category, 1, Integer::sum);
                        }
                    }
                }
            }
        }

        // Merge to global
        localKeywords.forEach((key, value) -> data.getKeywordCounts().merge(key, value, Integer::sum));
        localAuthors.forEach((key, value) -> data.getAuthorCounts().merge(key, value, Integer::sum));
        localLanguages.forEach((key, value) -> data.getLanguageCounts().merge(key, value, Integer::sum));
        localCategories.forEach((key, value) -> data.getCategoryCounts().merge(key, value, Integer::sum));
    }

    /**
     * Process keywords from an article's text
     * @param article - Article instance
     * @param matcher - Precompiled matcher for non-alpha characters
     * @param localKeywords - Local map to store keyword counts
     */
    private void processKeywords(Article article, Matcher matcher, Map<String, Integer> localKeywords) {
        String text = article.getText();
        if (text == null || text.isEmpty())
            return;

        String cleanedText = text.toLowerCase().replace('\n', ' ');
        String[] words = SPLIT.split(cleanedText);
        Set<String> uniqueWords = new HashSet<>();

        for (String word : words) {
            String cleanedWord = matcher.reset(word).replaceAll("");
            if (!cleanedWord.isEmpty() && !config.getLinkingWords().contains(cleanedWord)) {
                uniqueWords.add(cleanedWord);
            }
        }

        for (String word : uniqueWords) {
            localKeywords.merge(word, 1, Integer::sum);
        }
    }

    /**
     * Prepare final clean articles list
     */
    public void prepareData() {
        for (List<Article> buffer : threadValidArticles) {
            data.getCleanArticlesList().addAll(buffer);
        }
        // Sort clean articles by UUID
        data.getCleanArticlesList().sort(Comparator.comparing(Article::getUuid));
    }

    /**
     * Sort keywords by count descending, then alphabetically ascending
     * @param keywordCounts - Map of keywords to counts
     * @return Sorted list of map entries
     */
    public List<Map.Entry<String, Integer>> sortKeywords(Map<String, Integer> keywordCounts) {
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(keywordCounts.entrySet());

        sorted.sort((a, b) -> {
            int count = b.getValue().compareTo(a.getValue());
            if (count != 0)
                return count;
            return a.getKey().compareTo(b.getKey());
        });
        return sorted;
    }

    /**
     * Sort articles by published date descending, then by UUID ascending
     * @param articles - List of articles to sort
     * @return Sorted list of articles
     */
    public List<Article> sortArticles(List<Article> articles) {
        List<Article> sorted = new ArrayList<>(articles);

        sorted.sort((a, b) -> {
            int date = b.getPublished().compareTo(a.getPublished());
            if (date != 0)
                return date;
            return a.getUuid().compareTo(b.getUuid());
        });
        return sorted;
    }

    /**
     * Get the top entry from a ConcurrentHashMap based on value descending, then key descending
     * @param map - ConcurrentHashMap to search
     * @return Top map entry or null if empty
     */
    public Map.Entry<String, Integer> getTopEntry(ConcurrentHashMap<String, Integer> map) {
        return map.entrySet().stream().max((a, b) -> {
            int value = a.getValue().compareTo(b.getValue());
            if (value != 0)
                return value;
            return b.getKey().compareTo(a.getKey());
        }).orElse(null);
    }
}