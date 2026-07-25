import java.util.List;

public class Articles {
    private String uuid;
    private String url;
    private String author;
    private String published;
    private String title;
    private String text;
    private String language;
    private List<String> categories;

    public Articles() {}

    public Articles(String uuid, String url, String author, String published, String title, String text, String language, List<String> categories) {
        this.uuid = uuid;
        this.url = url;
        this.author = author;
        this.published = published;
        this.title = title;
        this.text = text;
        this.language = language;
        this.categories = categories;
    }

    public void setUuid(String uuid) {
        this.uuid = uuid;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public void setPublished(String published) {
        this.published = published;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setText(String text) {
        this.text = text;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public void setCategories(List<String> categories) {
        this.categories = categories;
    }

    public String getUuid() {
        return uuid;
    }

    public String getUrl() {
        return url;
    }

    public String getAuthor() {
        return author;
    }

    public String getPublished() {
        return published;
    }

    public String getTitle() {
        return title;
    }

    public String getText() {
        return text;
    }

    public String getLanguage() {
        return language;
    }

    public List<String> getCategories() {
        return categories;
    }

    public String toString() {
        return "uuid: " + uuid + "\nurl: " + url + "\nauthor: " + author + "\npublished: " + published + "\ntitle: " + title + "\ntext: " + text + "\nlanguage: " + language;
    }
}
