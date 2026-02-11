import java.io.*;
import java.util.*;

/**
 * Configurator class handling reading and storing input data
 */
public class Configurator {
    private final List<File> jsonFiles;
    private final List<String> languages;
    private final List<String> categories;
    private final List<String> linkingWords;

    /**
     * Constructor
     */
    public Configurator() {
        this.jsonFiles = new ArrayList<>();
        this.languages = new ArrayList<>();
        this.categories = new ArrayList<>();
        this.linkingWords = new ArrayList<>();
    }

    /**
     * Initializes input data from specified files
     * @param articlesPath - Path to articles list file
     * @param inputsPath - Path to inputs list file
     * @throws IOException - If an I/O error occurs
     */
    public void initInput(String articlesPath, String inputsPath) throws IOException {
        // Read Json files
        File articlesFile = new File(articlesPath);
        File articlesBaseDir = articlesFile.getParentFile();
        List<String> jsonRelPath = readFromFile(articlesFile);

        if (!jsonRelPath.isEmpty())
            jsonRelPath.removeFirst();

        for (String rel : jsonRelPath) {
            jsonFiles.add(new File(articlesBaseDir, rel));
        }

        // Read Input files
        File inputsFile = new File(inputsPath);
        File inputsBaseDir = inputsFile.getParentFile();
        List<String> auxFiles = readFromFile(inputsFile);

        if (!auxFiles.isEmpty())
            auxFiles.removeFirst();

        List<String> temp = readFromFile(new File(inputsBaseDir, auxFiles.getFirst()));
        if (!temp.isEmpty())
            temp.removeFirst();
        languages.addAll(temp);

        temp = readFromFile(new File(inputsBaseDir, auxFiles.get(1)));
        if (!temp.isEmpty())
            temp.removeFirst();
        categories.addAll(temp);

        temp = readFromFile(new File(inputsBaseDir, auxFiles.getLast()));
        if (!temp.isEmpty())
            temp.removeFirst();
        linkingWords.addAll(temp);
    }

    /**
     * Reads lines from a file
     * @param file - File to read from
     * @return List of non-empty lines
     * @throws IOException - If an I/O error occurs
     */
    private List<String> readFromFile(File file) throws IOException {
        List<String> lines = new ArrayList<>();

        try (Scanner scanner = new Scanner(file)) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (!line.isEmpty())
                    lines.add(line);
            }
        }

        return lines;
    }

    // Getters
    public List<File> getJsonFiles() {
        return jsonFiles;
    }

    public List<String> getLanguages() {
        return languages;
    }

    public List<String> getCategories() {
        return categories;
    }

    public List<String> getLinkingWords() {
        return linkingWords;
    }
}
