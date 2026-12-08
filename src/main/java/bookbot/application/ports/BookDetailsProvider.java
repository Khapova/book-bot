package bookbot.application.ports;

public interface BookDetailsProvider {
    String getCoverUrl(String bookTitle);
    String getDescription(String bookTitle);
}