import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ArticleData class for storing article-related data and statistics
 */
public class ArticleData {
    private final List<Article> cleanArticlesList;

    private final ConcurrentHashMap<String, Integer> uuids;
    private final ConcurrentHashMap<String, Integer> titles;

    private final ConcurrentHashMap<String, Integer> keywordCounts;
    private final ConcurrentHashMap<String, Integer> authorCounts;
    private final ConcurrentHashMap<String, Integer> languageCounts;
    private final ConcurrentHashMap<String, Integer> categoryCounts;

    private final AtomicInteger fileIdx;
    private final AtomicInteger languageIdx;
    private final AtomicInteger categoryIdx;
    private final AtomicInteger counterIdx;
    private final AtomicInteger processIdx;

    private Article mostRecentArticle;

    private final ObjectMapper objectMapper;

    /**
     * Constructor
     */
    public ArticleData() {
        this.cleanArticlesList = new ArrayList<>();

        this.uuids = new ConcurrentHashMap<>();
        this.titles = new ConcurrentHashMap<>();

        this.keywordCounts = new ConcurrentHashMap<>();
        this.authorCounts = new ConcurrentHashMap<>();
        this.languageCounts = new ConcurrentHashMap<>();
        this.categoryCounts = new ConcurrentHashMap<>();

        this.fileIdx = new AtomicInteger(0);
        this.languageIdx = new AtomicInteger(0);
        this.categoryIdx = new AtomicInteger(0);
        this.counterIdx = new AtomicInteger(0);
        this.processIdx = new AtomicInteger(0);

        this.mostRecentArticle = new Article();

        this.objectMapper = new ObjectMapper();
    }

    // Getters and Setters
    public List<Article> getCleanArticlesList() {
        return cleanArticlesList;
    }

    public ConcurrentHashMap<String, Integer> getUuids() {
        return uuids;
    }

    public ConcurrentHashMap<String, Integer> getTitles() {
        return titles;
    }

    public ConcurrentHashMap<String, Integer> getKeywordCounts() {
        return keywordCounts;
    }

    public ConcurrentHashMap<String, Integer> getAuthorCounts() {
        return authorCounts;
    }

    public ConcurrentHashMap<String, Integer> getLanguageCounts() {
        return languageCounts;
    }

    public ConcurrentHashMap<String, Integer> getCategoryCounts() {
        return categoryCounts;
    }

    public AtomicInteger getFileIdx() {
        return fileIdx;
    }

    public AtomicInteger getLanguageIdx() {
        return languageIdx;
    }

    public AtomicInteger getCategoryIdx() {
        return categoryIdx;
    }

    public AtomicInteger getCounterIdx() {
        return counterIdx;
    }

    public AtomicInteger getProcessIdx() {
        return processIdx;
    }

    public Article getMostRecentArticle() {
        return mostRecentArticle;
    }

    public void setMostRecentArticle(Article article) {
        this.mostRecentArticle = article;
    }

    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }
}
