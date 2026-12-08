package bookbot.infrastructure;

import bookbot.application.ports.BookDetailsProvider;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class GoogleBooksApiProvider implements BookDetailsProvider {
    private final OkHttpClient client = new OkHttpClient();

    // Вспомогательный метод, чтобы не дублировать код запроса
    private JsonObject fetchVolumeInfo(String bookTitle) {
        try {
            String query = bookTitle.replace(" ", "+");
            String url = "https://www.googleapis.com/books/v1/volumes?q=" + query;

            Request request = new Request.Builder().url(url).build();
            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) return null;

                String jsonResponse = response.body().string();
                JsonObject jsonObject = JsonParser.parseString(jsonResponse).getAsJsonObject();

                if (jsonObject.has("items")) {
                    JsonObject firstItem = jsonObject.getAsJsonArray("items").get(0).getAsJsonObject();
                    if (firstItem.has("volumeInfo")) {
                        return firstItem.getAsJsonObject("volumeInfo");
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Ошибка API: " + e.getMessage());
        }
        return null;
    }

    @Override
    public String getCoverUrl(String bookTitle) {
        JsonObject volumeInfo = fetchVolumeInfo(bookTitle);
        if (volumeInfo != null && volumeInfo.has("imageLinks")) {
            JsonObject imageLinks = volumeInfo.getAsJsonObject("imageLinks");
            if (imageLinks.has("thumbnail")) {
                // Меняем http на https для Telegram
                return imageLinks.get("thumbnail").getAsString().replace("http://", "https://");
            }
        }
        return null;
    }

    @Override
    public String getDescription(String bookTitle) {
        JsonObject volumeInfo = fetchVolumeInfo(bookTitle);
        if (volumeInfo != null && volumeInfo.has("description")) {
            return volumeInfo.get("description").getAsString();
        }
        return null;
    }
}