import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.*;
import java.util.*;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;

public class ProcessArticles implements Runnable {
    private int id;
    private int numThreads;
    private CyclicBarrier barrier;
    private List<String> articlesList;

    // constructor
    public ProcessArticles(int id, int numThreads, CyclicBarrier barrier, List<String> articlesList) {
        this.id = id;
        this.numThreads = numThreads;
        this.barrier = barrier;
        this.articlesList = articlesList;
    }

    @Override
    public void run() {
        // pentru a procesa fisierele json
        ObjectMapper mapper = new ObjectMapper();
        // lista locala in care salvez toate articolele
        List<Articles> localAllArticles = new ArrayList<>();

        try {
            // folosesc AtomicInteger ca fiecare thread sa citeasca fisiere,
            // iar munca se distribuie si in functie de dimensiunea fisierelor,
            // mai putin blocaj
            int i = Tema1.fileIndex.getAndIncrement();

            // citesc din lista cu fisierele json
            while (i < articlesList.size()) {
                // extrag calea
                String filePath = articlesList.get(i);
                // procesez fisierul json
                List<Articles> articles = mapper.readValue(new File(filePath), new TypeReference<List<Articles>>() {});

                // adaug in lista locala
                for (Articles article : articles) {
                    localAllArticles.add(article);
                }

                // incrementez indexul
                i = Tema1.fileIndex.getAndIncrement();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // adaug copia locala in variabila gloabala
        Tema1.allArticles.addAll(localAllArticles);

        try {
            barrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            e.printStackTrace();
        }

        // copii locale pentru a numara uuid si title, pentru eliminarea
        // duplicatelor
        Map<String, Integer> localUuidCount = new HashMap<>();
        Map<String, Integer> localTitleCount = new HashMap<>();

        // impart munca threadurilor pe portiuni separate
        int start = (int) (id * (double) Tema1.allArticles.size() / numThreads);
        int end = (int) Math.min((id + 1) * (double) Tema1.allArticles.size() / numThreads, Tema1.allArticles.size());

        // numar pentru fiecare cate aparitii are
        for (int i = start; i < end; i++) {
            Articles currentArticle = Tema1.allArticles.get(i);

            // adaug in hashmap-ul local
            localUuidCount.put(currentArticle.getUuid(), localUuidCount.getOrDefault(currentArticle.getUuid(), 0) + 1);
            localTitleCount.put(currentArticle.getTitle(), localTitleCount.getOrDefault(currentArticle.getTitle(), 0) + 1);
        }

        // adaug hashmap-ul local in cel global
        for (Map.Entry<String, Integer> entry : localUuidCount.entrySet()) {
            String uuid = entry.getKey();
            int count = entry.getValue();
            Tema1.uuidCount.putIfAbsent(uuid, new AtomicInteger(0));
            Tema1.uuidCount.get(uuid).addAndGet(count);
        }

        // adaug hashmap-ul local in cel global
        for (Map.Entry<String, Integer> entry : localTitleCount.entrySet()) {
            String title = entry.getKey();
            int count = entry.getValue();
            Tema1.titleCount.putIfAbsent(title, new AtomicInteger(0));
            Tema1.titleCount.get(title).addAndGet(count);
        }

        try {
            barrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            e.printStackTrace();
        }


        // copie locala pentru articole unice
        List<Articles> localUniqueArticles = new ArrayList<>();

        // impart munca threadurilor pe portiuni separate
        start = (int) (id * (double) Tema1.allArticles.size() / numThreads);
        end = (int) Math.min((id + 1) * (double) Tema1.allArticles.size() / numThreads, Tema1.allArticles.size());

        // acum elimin efectiv duplicatele, adica nu le adaug la lista finala
        for (int i = start; i < end; i++) {
            Articles currentArticle = Tema1.allArticles.get(i);

            String uuid = currentArticle.getUuid();
            int uuidCount = Tema1.uuidCount.get(uuid).get();
            String title = currentArticle.getTitle();
            int titleCount = Tema1.titleCount.get(title).get();

            // daca e unic, il adaug
            if (uuidCount == 1 && titleCount == 1) {
                localUniqueArticles.add(currentArticle);
            }
        }

        // adauga lista locala in cea globala
        Tema1.uniqueArticles.addAll(localUniqueArticles);

        try {
            barrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            e.printStackTrace();
        }

        // copie locala pt categorii
        Map<String, List<String>> localCategoriesList = new HashMap<>();

        // impart munca threadurilor pe portiuni separate
        start = (int) (id * (double) Tema1.uniqueArticles.size() / numThreads);
        end = (int) Math.min((id + 1) * (double) Tema1.uniqueArticles.size() / numThreads, Tema1.uniqueArticles.size());

        // procesez categoriile pentru fiecare articol
        for (int i = start; i < end; i++) {
            Articles currentArticle = Tema1.uniqueArticles.get(i);
            List<String> categories = currentArticle.getCategories();
            Set<String> uniqueCategories = new HashSet<>(categories);
            String language = currentArticle.getLanguage();

            for (String category : uniqueCategories) {
                if (Tema1.categoriesSet.contains(category)) {
                    String uuid = currentArticle.getUuid();
                    localCategoriesList.putIfAbsent(category, new ArrayList<>());
                    localCategoriesList.get(category).add(uuid);
                }
            }
        }

        // adaug hashmap-ul local in cel global
        for (Map.Entry<String, List<String>> entry : localCategoriesList.entrySet()) {
            String category = entry.getKey();
            List<String> categories = entry.getValue();
            Tema1.categoriesList.putIfAbsent(category, Collections.synchronizedList(new ArrayList<>()));
            Tema1.categoriesList.get(category).addAll(categories);
        }

        // copie locala pentru limbi
        Map<String, List<String>> localLanguagesList = new HashMap<>();

        // impart munca threadurilor pe portiuni separate
        start = (int) (id * (double) Tema1.uniqueArticles.size() / numThreads);
        end = (int) Math.min((id + 1) * (double) Tema1.uniqueArticles.size() / numThreads, Tema1.uniqueArticles.size());

        // procesez limbiile pentru fiecare articol
        for (int i = start; i < end; i++) {
            Articles currentArticle = Tema1.uniqueArticles.get(i);
            List<String> categories = currentArticle.getCategories();
            Set<String> uniqueCategories = new HashSet<>(categories);
            String language = currentArticle.getLanguage();

            if (Tema1.languagesSet.contains(language)) {
                String uuid = currentArticle.getUuid();
                String currentLanguage = language;
                localLanguagesList.putIfAbsent(language, new ArrayList<>());
                localLanguagesList.get(currentLanguage).add(uuid);
            }
        }

        // adaug hashmap-ul local in cel global
        for (Map.Entry<String, List<String>> entry : localLanguagesList.entrySet()) {
            String language = entry.getKey();
            List<String> languages = entry.getValue();
            Tema1.languagesList.putIfAbsent(language, Collections.synchronizedList(new ArrayList<>()));
            Tema1.languagesList.get(language).addAll(languages);
        }

        try {
            barrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            e.printStackTrace();
        }

        // fac fisierul pt categorii
        start = (int) (id * (double) Tema1.categories.size() / numThreads);
        end = (int) Math.min((id + 1) * (double) Tema1.categories.size() / numThreads, Tema1.categories.size());

        // fiecare thread scrie cate o portiune din variabila globala
        for (int i = start; i < end; i++) {
            String category = Tema1.categories.get(i);
            List<String> uuids = Tema1.categoriesList.get(category);

            // doar daca am articole
            if (uuids != null && !uuids.isEmpty()) {
                // sortez uuid-urile lexicografic
                Collections.sort(uuids);

                // normalizarea categoriei
                String fileName = category.replace(",", "").replaceAll("\\s+", "_") + ".txt";

                try {
                    // scriere in fisier
                    BufferedWriter bw = new BufferedWriter(new FileWriter(fileName));
                    for (String uuid : uuids) {
                        bw.write(uuid);
                        bw.write("\n");
                    }

                    bw.close();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }

        // fac fisierul pt limbi
        start = (int) (id * (double) Tema1.languages.size() / numThreads);
        end = (int) Math.min((id + 1) * (double) Tema1.languages.size() / numThreads, Tema1.languages.size());

        // fiecare thread scrie cate o portiune din variabila globala
        for (int i = start; i < end; i++) {
            String language = Tema1.languages.get(i);
            List<String> uuids = Tema1.languagesList.get(language);

            // doar daca am articole
            if (uuids != null && !uuids.isEmpty()) {
                // sortez uuid-urile lexicografic
                Collections.sort(uuids);

                String fileName = language + ".txt";

                try {
                    // scrierea in fisier
                    BufferedWriter bw = new BufferedWriter(new FileWriter(fileName));
                    for (String uuid : uuids) {
                        bw.write(uuid);
                        bw.write("\n");
                    }

                    bw.close();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }

        // cu threadul 0 sortez articolele pentru all_articles.txt
        if (id == 0) {
            // ii dau copiei globala articolele unice obtinute
            Tema1.sortedArticles = new ArrayList<>(Tema1.uniqueArticles);

            // sortare
            Collections.sort(Tema1.sortedArticles, (a, b) -> {
                int cmp = b.getPublished().compareTo(a.getPublished());

                // daca sunt egale, compar uuid
                if (cmp == 0) {
                    return a.getUuid().compareTo(b.getUuid());
                }

                return cmp;
            });
        }

        try {
            barrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            e.printStackTrace();
        }

        // pentru all_articles, fac concatenarea paralelizata intre uuid si published
        start = (int) (id * (double) Tema1.sortedArticles.size() / numThreads);
        end = (int) Math.min((id + 1) * (double) Tema1.sortedArticles.size() / numThreads, Tema1.sortedArticles.size());

        StringBuilder sbAll = new StringBuilder();

        // concatenez uuid cu data publicarii
        for (int i = start; i < end; i++) {
            Articles article = Tema1.sortedArticles.get(i);
            sbAll.append(article.getUuid()).append(" ").append(article.getPublished()).append("\n");
        }

        // transform in stringuri
        Tema1.threadBuffer[id] = sbAll.toString();

        try {
            barrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            e.printStackTrace();
        }

        // cu threadul 0, scriu fisierul all_articles.txt
        if (id == 0) {
            String fileName = "all_articles.txt";

            try {
                // scriere in fisier
                BufferedWriter bw = new BufferedWriter(new FileWriter(fileName));

                // parcurg concatenarile salvate in vector
                for (int i = 0; i < numThreads; i++) {
                    if (Tema1.threadBuffer[i] != null) {
                        bw.write(Tema1.threadBuffer[i]);
                    }
                }

                bw.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        // copie locala pt cuvinte de interes
        Map<String, Integer> localEnglishLinkingWordsCount = new HashMap<>();

        // impart munca threadurilor pe portiuni separate
        start = (int) (id * (double) Tema1.uniqueArticles.size() / numThreads);
        end = (int) Math.min((id + 1) * (double) Tema1.uniqueArticles.size() / numThreads, Tema1.uniqueArticles.size());

        // parcurg articolele si verific daca sunt in limba engleza
        // daca da, extrag textul, altfel sar peste
        for (int i = start; i < end; i++) {
            Articles currentArticle = Tema1.uniqueArticles.get(i);
            String language = currentArticle.getLanguage();

            if (language.equals("english")) {
                String text = currentArticle.getText();
                if (text == null || text.isEmpty()) {
                    continue;
                }

                // transform in litere mici
                String textLowerCase = text.toLowerCase();
                // elimin caracterele de tip new line etc
                String textCleaned = textLowerCase.replace('\n', ' ').replace('\t', ' ').replace('\r', ' ');
                // impart textul in cuvinte
                String[] splitText = textCleaned.split(" ");

                // retin doar cuvintele care apar macar o data
                Set<String> wordsUnique = new HashSet<>();
                for (String word : splitText) {
                    // inlocuiesc simbolurile precum "-"
                    String replaceSymbols = word.replaceAll("[^a-zA-Z]", "");

                    // adaug in lista cuvintele care respecta condita ca nu se afla in fisierul dat ca input
                    if (replaceSymbols.length() > 0 && !Tema1.englishLinkingWordsSet.contains(replaceSymbols)) {
                        wordsUnique.add(replaceSymbols);
                    }
                }

                // construiesc hashmap-ul
                for (String word : wordsUnique) {
                    localEnglishLinkingWordsCount.put(word, localEnglishLinkingWordsCount.getOrDefault(word, 0) + 1);
                }
            }
        }

        // adaug hashmap-ul local in cel global
        for (Map.Entry<String, Integer> entry : localEnglishLinkingWordsCount.entrySet()) {
            String word = entry.getKey();
            int count = entry.getValue();
            Tema1.englishLinkingWordsCount.putIfAbsent(word, new AtomicInteger(0));
            Tema1.englishLinkingWordsCount.get(word).addAndGet(count);
        }

        try {
            barrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            e.printStackTrace();
        }

        // tot cu threadul 0, scriu fisierul keywords_count.txt
        if (id == 0) {
            // iau o copie locala
            List<Map.Entry<String, AtomicInteger>> sortedKeywords = new ArrayList<>(Tema1.englishLinkingWordsCount.entrySet());

            // trebuie sa sortez descrescator dupa numarul de articole
            Collections.sort(sortedKeywords, (a, b) -> {
                int count1 = a.getValue().get();
                int count2 = b.getValue().get();

                // daca sunt egale, compar uuid
                if (count1 != count2) {
                    return count2 - count1;
                }

                return a.getKey().compareTo(b.getKey());
            });

            // calculez cel mai des folosit cuvant si de cate ori apare
            // in 2 variabile globale
            if (!sortedKeywords.isEmpty()) {
                Map.Entry<String, AtomicInteger> best = sortedKeywords.get(0);
                Tema1.bestKeyWord = best.getKey();
                Tema1.bestKeywordCount = best.getValue().get();
            }

            // scriu in fisier cuvintele de interes
            String fileName = "keywords_count.txt";

            try {
                BufferedWriter bw = new BufferedWriter(new FileWriter(fileName));

                for (Map.Entry<String, AtomicInteger> entry : sortedKeywords) {
                    String concatenare = entry.getKey() + " " + entry.getValue().get();
                    bw.write(concatenare);
                    bw.write("\n");
                }

                bw.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        // copie locala pt best author
        Map<String, Integer> localBestAuthorCount = new HashMap<>();

        // impart munca threadurilor pe portiuni separate
        start = (int) (id * (double) Tema1.uniqueArticles.size() / numThreads);
        end = (int) Math.min((id + 1) * (double) Tema1.uniqueArticles.size() / numThreads, Tema1.uniqueArticles.size());

        // calculez cate articole are fiecare autor
        for (int i = start; i < end; i++) {
            Articles currentArticle = Tema1.uniqueArticles.get(i);
            String authorName = currentArticle.getAuthor();

            localBestAuthorCount.put(authorName, localBestAuthorCount.getOrDefault(authorName, 0) + 1);
        }

        // adaug hashmap-ul local in cel global
        for (Map.Entry<String, Integer> entry : localBestAuthorCount.entrySet()) {
            String authorName = entry.getKey();
            int count = entry.getValue();
            Tema1.bestAuthorCount.putIfAbsent(authorName, new AtomicInteger(0));
            Tema1.bestAuthorCount.get(authorName).addAndGet(count);
        }

        try {
            barrier.await();
        } catch (InterruptedException | BrokenBarrierException e) {
            e.printStackTrace();
        }

        // rapoarte statistice
        if (id == 0) {
            String fileName = "reports.txt";

            // calculez numarul de duplicate
            int duplicatesFound = Tema1.allArticles.size() - Tema1.uniqueArticles.size();

            // calculez numarul de articole unice
            int uniqueArticles = Tema1.uniqueArticles.size();

            // cel mai recent articol
            Articles mostRecentArticle = Tema1.sortedArticles.get(0);

            // calculez best author
            int countBestAuthor = 0;
            String authorMax = "";

            // parcurg autorii si verific care are cele mai multe articole
            for (String authorName : Tema1.bestAuthorCount.keySet()) {
                int count = Tema1.bestAuthorCount.get(authorName).get();
                if (count > countBestAuthor) {
                    countBestAuthor = count;
                    authorMax = authorName;
                } else if (count == countBestAuthor) {
                    if (authorName.compareTo(authorMax) > 0) {
                        authorMax = authorName;
                    }
                }
            }

            // concatenare pentru scrierea in fisier
            String bestAuthor = authorMax + " " + countBestAuthor;

            // calculez best language
            int countTopLanguage = 0;
            String languageMax = "";

            // parcurg limbiile si verific care limba a fost folosita cel mai des
            for (String language : Tema1.languagesList.keySet()) {
                List<String> uuid = Tema1.languagesList.get(language);
                int count = uuid.size();
                if (count > countTopLanguage) {
                    countTopLanguage = count;
                    languageMax = language;
                } else if (count == countTopLanguage) {
                    if (language.compareTo(languageMax) < 0) {
                        languageMax = language;
                    }
                }
            }

            // concatenare pentru scrierea in fisier
            String topLanguage = languageMax + " " + countTopLanguage;

            // calculez best category
            int countTopCategory = 0;
            String categoryMax = "";

            // parcurg categoriile si verific care a fost folosit cel mai mult
            for (String category : Tema1.categoriesList.keySet()) {
                List<String> uuid = Tema1.categoriesList.get(category);
                int count = uuid.size();
                if (count > countTopCategory) {
                    countTopCategory = count;
                    categoryMax = category;
                } else if (count == countTopCategory) {
                    if (category.compareTo(categoryMax) < 0) {
                        categoryMax = category;
                    }
                }
            }

            // concatenare pentru scrierea in fisier
            String topCategoryNormalize = categoryMax.replace(",", "").replaceAll("\\s+", "_");
            String topCategory = topCategoryNormalize + " " + countTopCategory;

            // concatenare pentru scrierea in fisier
            String mostRecentArticleData = mostRecentArticle.getPublished() + " " + mostRecentArticle.getUrl();
            String topKeyWordEn = Tema1.bestKeyWord + " " + Tema1.bestKeywordCount;

            try {
                // scriere in fisier
                BufferedWriter bw = new BufferedWriter(new FileWriter(fileName));

                bw.write("duplicates_found - " + duplicatesFound);
                bw.write("\n");
                bw.write("unique_articles - " + uniqueArticles);
                bw.write("\n");
                bw.write("best_author - " + bestAuthor);
                bw.write("\n");
                bw.write("top_language - " + topLanguage);
                bw.write("\n");
                bw.write("top_category - " + topCategory);
                bw.write("\n");
                bw.write("most_recent_article - " + mostRecentArticleData);
                bw.write("\n");
                bw.write("top_keyword_en - " + topKeyWordEn);
                bw.write("\n");

                bw.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }
}