package bookbot.presentation.telegram;

import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.model.request.InlineKeyboardButton;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.model.request.ParseMode;
import com.pengrad.telegrambot.request.AnswerCallbackQuery;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.request.SendPhoto;

import bookbot.application.AnswerQuestion;
import bookbot.application.AnswerResult;
import bookbot.application.BookData;
import bookbot.application.NextQuestionResult;
import bookbot.application.QuestionData;
import bookbot.application.RecommendationResult;
import bookbot.application.ResetQuiz;
import bookbot.application.StartQuiz;
import bookbot.application.ports.BookDetailsProvider; 

public class TelegramBotHandler {
    private final com.pengrad.telegrambot.TelegramBot bot;
    private final StartQuiz startQuiz;
    private final AnswerQuestion answerQuestion;
    private final ResetQuiz resetQuiz;
    private final BookDetailsProvider bookDetailsProvider;


    public TelegramBotHandler(String token, StartQuiz startQuiz, AnswerQuestion answerQuestion, ResetQuiz resetQuiz, BookDetailsProvider bookDetailsProvider) {
        this.bot = new com.pengrad.telegrambot.TelegramBot(token);
        this.startQuiz = startQuiz;
        this.answerQuestion = answerQuestion;
        this.resetQuiz = resetQuiz;
        this.bookDetailsProvider = bookDetailsProvider;
    }

    public void start() {
        bot.setUpdatesListener(updates -> {
            for (Update update : updates) {
                handleUpdate(update);
            }
            return UpdatesListener.CONFIRMED_UPDATES_ALL;
        });

        System.out.println("Бот запущен и слушает Телеграм");
    }

    private void handleUpdate(Update update) {
        if ((update.message() != null) && (update.message().text() != null)) {
            long userId = update.message().from().id();
            String text = update.message().text();

            if (text.equals("/start")) {
                String greeting = "Привет, я бот-рекомендатель!";
                bot.execute(new SendMessage(userId, greeting));
                extracted(userId);
                QuestionData questionData = startQuiz.run(userId);
                sendQuestion(userId, questionData);
            }
            else if (text.equals("/reset")) {
                resetQuiz.run(userId);
                QuestionData questionData = startQuiz.run(userId);
                sendQuestion(userId, questionData);
            }
            else if (text.equals("/help")) {
                extracted(userId);
            }
            else {
                bot.execute(new SendMessage(userId, "Пожалуйста, используйте кнопки для ответа"));
            }
        }
        if (update.callbackQuery() != null) {
            long userId = update.callbackQuery().from().id();
            String answer = update.callbackQuery().data();

            bot.execute(new AnswerCallbackQuery(update.callbackQuery().id()));

            try {
                AnswerResult result = answerQuestion.run(userId, answer);
                if (result instanceof NextQuestionResult nextQuestionResult) {
                    QuestionData questionData = nextQuestionResult.getNextQuestion();
                    sendQuestion(userId, questionData);
                }
                else if (result instanceof RecommendationResult recommendationResult) {
                    sendRecommendations(userId, recommendationResult);
                }
            }
            catch (IllegalArgumentException | IllegalStateException e) {
                bot.execute(new SendMessage(userId, "Ошибка: " + e.getMessage() + "\nНапишите /start, чтобы начать заново."));
            }
        }

    }
    
    
    private void sendQuestion(long userId, QuestionData questionData) {
    	InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
    	
    	for (String option : questionData.getOptions()) {
    		InlineKeyboardButton button = new InlineKeyboardButton(option).callbackData(option);
    		keyboard.addRow(button);
    		
    	}
    	SendMessage message = new SendMessage(userId, questionData.getText());
        message.replyMarkup(keyboard);
        bot.execute(message);
    }
    
    private void sendRecommendations(long userId, RecommendationResult result) {
        bot.execute(new SendMessage(userId, "Вот что вам может понравиться:"));

        for (BookData book : result.getRecommendation().getBooks()) {
           
            String caption = book.getTitle() + " — " + book.getAuthor();
            
         
            String description = bookDetailsProvider.getDescription(book.getTitle());
            if (description != null && !description.isEmpty()) {
        
                if (description.length() > 700) {
                    description = description.substring(0, 700) + "...";
                }
                caption += "\n\n" + description;
            }

            String coverUrl = bookDetailsProvider.getCoverUrl(book.getTitle());

            if (coverUrl != null) {
               
                SendPhoto sendPhoto = new SendPhoto(userId, coverUrl)
                        .caption(caption); 
                
                com.pengrad.telegrambot.response.BaseResponse response = bot.execute(sendPhoto);
                if (!response.isOk()) {
                    System.out.println("ОШИБКА ФОТО: " + response.description());
                   
                    bot.execute(new SendMessage(userId, caption));
                }
            } else {
                
                bot.execute(new SendMessage(userId, caption));
            }
        }

        bot.execute(new SendMessage(userId, "Чтобы начать заново, напишите /start"));
    }

       
        

    private void extracted(long userId) {
        String text = "Отвечай на мои вопросы, пиши только те варианты, которые я тебе предложил\n" +
        "Если тебе что-то не понравилось, и ты захотел заново начать опрос, напиши /reset\n" +
        "Если тебе понадобилась помощь, напиши /help\n";
        bot.execute(new SendMessage(userId, text));
    }

}
