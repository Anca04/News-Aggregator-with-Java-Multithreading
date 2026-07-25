import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;

public class Tema1 {
    // variabile locale pentru main
    public static List<String> languages = new ArrayList<>();
    public static Set<String> languagesSet = new HashSet<>();
    public static List<String> categories = new ArrayList<>();
    public static Set<String> categoriesSet = new HashSet<>();
    public static List<String> englishLinkingWords = new ArrayList<>();
    public static Set<String> englishLinkingWordsSet = new HashSet<>();

    // variabile globale
    public static AtomicInteger fileIndex = new AtomicInteger(0); // cand citesc json pentru objectMapper
    public static List<Articles> allArticles = Collections.synchronizedList(new ArrayList<>());
    public static ConcurrentHashMap<String, AtomicInteger> uuidCount = new ConcurrentHashMap<>();
    public static ConcurrentHashMap<String, AtomicInteger> titleCount = new ConcurrentHashMap<>();
    public static List<Articles> uniqueArticles = Collections.synchronizedList(new ArrayList<>());
    public static ConcurrentHashMap<String, List<String>> categoriesList = new ConcurrentHashMap<>();
    public static ConcurrentHashMap<String, List<String>> languagesList = new ConcurrentHashMap<>();
    public static List<Articles> sortedArticles = new ArrayList<>();
    public static String[] threadBuffer;
    public static String bestKeyWord = "";
    public static int bestKeywordCount = 0;
    public static ConcurrentHashMap<String, AtomicInteger> englishLinkingWordsCount = new ConcurrentHashMap<>();
    public static ConcurrentHashMap<String, AtomicInteger> bestAuthorCount = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        if (args.length != 3) {
            System.out.printf("Rulare: java Tema1 <numar_threads> <fisier_articole> <fisier_suplimentar>\n");
            return;
        }

        // citire numar threaduri input
        int numThreads = Integer.parseInt(args[0]);

        // initializare vector pentru threaduri si bariera
        Thread[] threads = new Thread[numThreads];
        CyclicBarrier barrier = new CyclicBarrier(numThreads);
        threadBuffer = new String[numThreads];

        // citesc calea catre articole si initializez lista unde voi pastra caile
        // catre articole
        String articlesPath = args[1];
        List<String> articleList = new ArrayList<String>();
        BufferedReader brArticle = null;

        try {
            // extrag calea catre fisier
            File fArticles = new File(articlesPath);
            // obtin folderul unde se afla fisierul
            File parentDir = fArticles.getParentFile();

            // deschid fisierul articles.txt
            brArticle = new BufferedReader(new FileReader(articlesPath));
            String line = brArticle.readLine();
            if (line == null) {
                System.out.printf("Fisier gol sau nu a citit bine: " + articlesPath + "\n");
                return;
            }

            // extrag cate fisiere am
            int numFiles = Integer.parseInt(line.trim());

            // citesc caile catre fisierele json
            for (int i = 0; i < numFiles; i++) {
                line = brArticle.readLine();

                if (line == null) {
                    break;
                } else {
                    // construiesc calea completa catre json
                    File fullPath = new File(parentDir, line.trim());
                    // obtin calea fara ..
                    articleList.add(fullPath.getCanonicalPath());
                }
            }
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        // citesc calea catre input si initializez lista unde voi pastra
        // continutul
        String inputPath = args[2];
        List<String> inputList = new ArrayList<String>();
        BufferedReader brInput = null;
        String languagesPath;
        String categoriesPath;
        String englishLinkingWordsPath;

        try {
            // extrag calea catre fisier
            File fInput = new File(inputPath);
            // obtin folderul unde se afla fisierul
            File parentDir = fInput.getParentFile();

            // deschid fisierul inputs.txt
            brInput = new BufferedReader(new FileReader(inputPath));
            String line = brInput.readLine();
            if (line == null) {
                System.out.printf("Fisier gol sau nu a citit bine: " + articlesPath + "\n");
                return;
            }

            // extrag cate fisiere am
            int numFiles = Integer.parseInt(line.trim());

            // citesc caile catre fisierele
            for (int i = 0; i < numFiles; i++) {
                line = brInput.readLine();

                if (line == null) {
                    break;
                } else {
                    // construiesc calea completa catre fisier
                    File fullPath = new File(parentDir, line.trim());
                    // obtin calea fara ..
                    inputList.add(fullPath.getCanonicalPath());
                }
            }

            // distribui caile catre categori, limbi si keywords
            languagesPath = inputList.get(0);
            categoriesPath = inputList.get(1);
            englishLinkingWordsPath = inputList.get(2);
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        // pentru ca sunt destul de mici fisierele de la input, le citesc secvential
        BufferedReader brLanguages = null;
        try {
            brLanguages = new BufferedReader(new FileReader(languagesPath));
            String line = brLanguages.readLine();

            if (line == null) {
                System.out.printf("Fisier gol sau nu a citit bine: " + languagesPath + "\n");
                return;
            }

            // citesc cate limbi am
            int numLanguages = Integer.parseInt(line.trim());

            // citesc limbiile
            for (int i = 0; i < numLanguages; i++) {
                line = brLanguages.readLine();
                if (line == null) {
                    break;
                } else {
                    // le salvez intr-o lista, dar si intr-un set ca sa nu am
                    // duplicate
                    languages.add(line.trim());
                    languagesSet.add(line.trim());
                }
            }
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        BufferedReader brCategories = null;
        try {
            brCategories = new BufferedReader(new FileReader(categoriesPath));
            String line = brCategories.readLine();

            if (line == null) {
                System.out.printf("Fisier gol sau nu a citit bine: " + categoriesPath + "\n");
                return;
            }

            // citesc cate categorii am
            int numCategories = Integer.parseInt(line.trim());

            // citesc categoriile
            for (int i = 0; i < numCategories; i++) {
                line = brCategories.readLine();
                if (line == null) {
                    break;
                } else {
                    // le salvez intr-o lista, dar si intr-un set ca sa nu am
                    // duplicate
                    categories.add(line.trim());
                    categoriesSet.add(line.trim());
                }
            }
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        BufferedReader brEnglishLinkingWords = null;
        try {
            brEnglishLinkingWords = new BufferedReader(new FileReader(englishLinkingWordsPath));
            String line = brEnglishLinkingWords.readLine();

            if (line == null) {
                System.out.printf("Fisier gol sau nu a citit bine: " + englishLinkingWordsPath + "\n");
                return;
            }

            // citesc cate keywords am
            int numEnglishlinkingWords = Integer.parseInt(line.trim());

            // citesc keywords-urile
            for (int i = 0; i < numEnglishlinkingWords; i++) {
                line = brEnglishLinkingWords.readLine();
                if (line == null) {
                    break;
                } else {
                    // le salvez intr-o lista, dar si intr-un set ca sa nu am
                    // duplicate
                    englishLinkingWords.add(line.trim().toLowerCase());
                    englishLinkingWordsSet.add(line.trim().toLowerCase());
                }
            }
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        // initializez threadurile
        for (int i = 0; i < numThreads; i++) {
            threads[i] = new Thread(new ProcessArticles(i, numThreads, barrier, articleList));
        }

        // pornesc threadurile
        for (int i = 0; i < numThreads; i++) {
            threads[i].start();
        }

        // astept sa termine threadurile si le dau join
        for (int i = 0; i < numThreads; i++) {
            try {
                threads[i].join();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }
}
