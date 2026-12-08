package bookbot;

import bookbot.application.AnswerQuestion;
import bookbot.application.ResetQuiz;
import bookbot.application.StartQuiz;
import bookbot.application.ports.BookDetailsProvider;
import bookbot.application.ports.BookProvider;
import bookbot.application.ports.QuizStateStorage;
import bookbot.domain.Recommender;
import bookbot.infrastructure.GoogleBooksApiProvider;
import bookbot.infrastructure.SQLiteBookProvider;
import bookbot.infrastructure.SQLiteQuizStorage;
import bookbot.presentation.telegram.TelegramBotHandler;



public class Main {

    public static void main(String[] args) {
    	QuizStateStorage storage = new SQLiteQuizStorage();
        BookProvider bookProvider = new SQLiteBookProvider();
        Recommender recommender = new Recommender(bookProvider.getAllBooks());

        StartQuiz startQuiz = new StartQuiz(storage);
        AnswerQuestion answerQuestion = new AnswerQuestion(storage, recommender);
        ResetQuiz resetQuiz = new ResetQuiz(storage);
        BookDetailsProvider bookDetailsProvider = new GoogleBooksApiProvider();
        
        String token = "9153336235:AAEW2g3CRH62GxITT3u-vzgj7O20RaqFMJ4";
        TelegramBotHandler botHandler = new TelegramBotHandler(token, startQuiz, answerQuestion, resetQuiz, bookDetailsProvider);
        botHandler.start();
    }
}

        

      