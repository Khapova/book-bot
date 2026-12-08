package bookbot.infrastructure;

import bookbot.application.ports.QuizStateStorage;
import bookbot.domain.Quiz;
import com.google.gson.Gson;
import kotlin.OverloadResolutionByLambdaReturnType;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SQLiteQuizStorage implements QuizStateStorage {
    private final String url = "jdbc:sqlite:books.db";
    private final Gson gson = new Gson();

    @Override
    public void save(long userId, Quiz quiz) {
        String quizJson = gson.toJson(quiz);
        String currentTime = java.time.LocalDateTime.now().toString();

        String sql = "INSERT INTO quiz_state(user_id, quiz_json, updated_at) VALUES(?, ?, ?) " +
                "ON CONFLICT(user_id) DO UPDATE SET quiz_json = ?, updated_at = ?";

        try (Connection conn = DriverManager.getConnection(url);
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, userId);
            pstmt.setString(2, quizJson);
            pstmt.setString(3, currentTime);
            pstmt.setString(4, quizJson);
            pstmt.setString(5, currentTime);
            pstmt.executeUpdate();
        }
        catch (SQLException e) {
            throw new RuntimeException("Ошибка сохранения запроса", e);
        }
    }

    @Override
    public Quiz get(long userId) {
        String sql = "SELECT quiz_json FROM quiz_state WHERE user_id = ?";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, userId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String quizJson = rs.getString("quiz_json");
                return gson.fromJson(quizJson, Quiz.class);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка чтения опроса", e);
        }
        return null;
    }

    @Override
    public void delete(long userId) {
        String sql = "DELETE FROM quiz_state WHERE user_id = ?";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, userId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка удаления опроса", e);
        }
    }
}
