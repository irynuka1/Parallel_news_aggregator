import java.io.*;
import java.util.*;

/**
 * Output class handling writing output files
 */
public class Output {
    private final ArticleData data;
    private final Configurator config;
    private final ProcessLogic processLogic;
    private final int numThreads;

    /**
     * Constructor
     * @param data - ArticleData instance
     * @param config - Configurator instance
     * @param processLogic - ProcessLogic instance
     * @param numThreads - Number of threads
     */
    public Output(ArticleData data, Configurator config, ProcessLogic processLogic, int numThreads) {
        this.data = data;
        this.config = config;
        this.processLogic = processLogic;
        this.numThreads = numThreads;
    }

    /**
     * Writes category files in parallel
     */
    public void writeCategories() {
        int totalSize = config.getCategories().size();
        int chunkSize = totalSize / numThreads;

        while (true) {
            int start = data.getCategoryIdx().getAndAdd(chunkSize);
            if (start >= totalSize)
                break;
            int end = Math.min(start + chunkSize, totalSize);

            for (int i = start; i < end; i++) {
                writeCategoryFile(config.getCategories().get(i), data.getCleanArticlesList());
            }
        }
    }

    /**
     * Writes category files in parallel
     */
    public void writeLanguages() {
        int totalSize = config.getLanguages().size();
        int chunkSize = totalSize / numThreads;

        while (true) {
            int start = data.getLanguageIdx().getAndAdd(chunkSize);
            if (start >= totalSize)
                break;
            int end = Math.min(start + chunkSize, totalSize);

            for (int i = start; i < end; i++) {
                writeLanguageFile(config.getLanguages().get(i), data.getCleanArticlesList());
            }
        }
    }

    /**
     * Writes a single category file
     * @param category - Category name
     * @param articles - List of articles
     */
    private void writeCategoryFile(String category, List<Article> articles) {
        String filename = category.replace(",", "").replace(" ", "_") + ".txt";

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))) {
            boolean hasContent = false;
            for (Article article : articles) {
                if (article.getCategories().contains(category)) {
                    writer.write(article.getUuid());
                    writer.newLine();
                    hasContent = true;
                }
            }

            if (!hasContent) {
                writer.close();
                new File(filename).delete();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Writes a single language file
     * @param language - Language
     * @param articles - List of articles
     */
    private void writeLanguageFile(String language, List<Article> articles) {
        String filename = language + ".txt";

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))) {
            boolean hasContent = false;
            for (Article article : articles) {
                if (language.equals(article.getLanguage())) {
                    writer.write(article.getUuid());
                    writer.newLine();
                    hasContent = true;
                }
            }

            if (!hasContent) {
                writer.close();
                new File(filename).delete();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Writes keywords_count.txt with sorted keywords
     */
    public void writeKeywordsFile() {
        List<Map.Entry<String, Integer>> keywords = processLogic.sortKeywords(data.getKeywordCounts());

        try (BufferedWriter writer = new BufferedWriter(new FileWriter("keywords_count.txt"))) {
            for (Map.Entry<String, Integer> keyword : keywords) {
                writer.write(keyword.getKey() + " " + keyword.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Writes all_articles.txt with sorted articles
     * @param articles - List of articles
     */
    public void writeArticleFile(List<Article> articles) {
        List<Article> sortedArticles = processLogic.sortArticles(articles);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter("all_articles.txt"))) {
            for (Article article : sortedArticles) {
                writer.write(article.getUuid() + " " + article.getPublished());
                writer.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        if (!sortedArticles.isEmpty()) {
            data.setMostRecentArticle(sortedArticles.getFirst());
        } else {
            data.setMostRecentArticle(null);
        }
    }

    /**
     * Writes reports.txt with all the statistics
     */
    public void writeReportsFile() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("reports.txt"))) {
            long totalArticles = 0;
            for (Integer count : data.getUuids().values()) {
                if (count != null) {
                    totalArticles += count.longValue();
                }
            }

            writer.write("duplicates_found - " + (totalArticles - data.getCleanArticlesList().size()));
            writer.newLine();

            writer.write("unique_articles - " + data.getCleanArticlesList().size());
            writer.newLine();

            Map.Entry<String, Integer> bestAuthor = processLogic.getTopEntry(data.getAuthorCounts());
            if (bestAuthor != null) {
                writer.write("best_author - " + bestAuthor.getKey() + " " + bestAuthor.getValue());
                writer.newLine();
            }

            Map.Entry<String, Integer> topLanguage = processLogic.getTopEntry(data.getLanguageCounts());
            if (topLanguage != null) {
                writer.write("top_language - " + topLanguage.getKey() + " " + topLanguage.getValue());
                writer.newLine();
            }

            Map.Entry<String, Integer> topCategory = processLogic.getTopEntry(data.getCategoryCounts());
            if (topCategory != null) {
                String categoryFormat = topCategory.getKey().replace(",", "").replace(" ", "_");
                writer.write("top_category - " + categoryFormat + " " + topCategory.getValue());
                writer.newLine();
            }

            Article mostRecent = data.getMostRecentArticle();
            if (mostRecent != null) {
                writer.write("most_recent_article - " + mostRecent.getPublished() + " " + mostRecent.getUrl());
                writer.newLine();
            }

            Map.Entry<String, Integer> topKeyword = processLogic.getTopEntry(data.getKeywordCounts());
            if (topKeyword != null) {
                writer.write("top_keyword_en - " + topKeyword.getKey() + " " + topKeyword.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
