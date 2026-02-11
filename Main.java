import java.util.concurrent.CyclicBarrier;

public class Main {
    public static Configurator config;
    public static ArticleData data;
    public static ProcessLogic processLogic;
    public static Output output;
    public static CyclicBarrier barrier;

    public static void main(String[] args) {
        if (args.length < 3) {
            System.err.println("Incorrect number of arguments!");
            return;
        }

        // Input arguments
        int numThreads = Integer.parseInt(args[0]);
        String articlesPath = args[1];
        String inputsPath = args[2];

        try {
            config = new Configurator();
            config.initInput(articlesPath, inputsPath);

            data = new ArticleData();

            processLogic = new ProcessLogic(data, config, numThreads);

            output = new Output(data, config, processLogic, numThreads);

            barrier = new CyclicBarrier(numThreads);

            // Create and start threads
            Thread[] threads = new Thread[numThreads];
            for (int i = 0; i < numThreads; i++) {
                final int threadId = i;
                threads[i] = new Thread(() -> process(threadId));
                threads[i].start();
            }

            for (Thread t : threads) {
                t.join();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Process method executed by each thread
     * @param threadId - ID of the current thread
     */
    private static void process(int threadId) {
        try {
            processLogic.readJsonFiles(threadId);
            barrier.await();

            if (threadId == 0) {
                processLogic.mergeArticles();
            }
            barrier.await();

            processLogic.countDuplicates();
            barrier.await();

            processLogic.processArticles(threadId);
            barrier.await();

            if (threadId == 0) {
                processLogic.prepareData();
            }
            barrier.await();

            output.writeCategories();
            output.writeLanguages();
            barrier.await();

            if (threadId == 0) {
                output.writeKeywordsFile();
                output.writeArticleFile(data.getCleanArticlesList());
                output.writeReportsFile();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}