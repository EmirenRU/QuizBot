package org.emiren.exambot.service;

import com.pengrad.telegrambot.model.Document;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.model.request.Keyboard;
import com.pengrad.telegrambot.model.request.ReplyKeyboardMarkup;
import org.emiren.exambot.dto.ActiveSession;

public interface CommandHandler {

    void startCommand(Update update);
    void sendMessageWithKeyboard(String chatId, String response, Keyboard keyboard);
    Message sendMessage(String chatId, String message);
    void removeInlineKeyboard(Long chatId, Integer messageId, String newText);
    void handleCommand(String command, Update update);
    ReplyKeyboardMarkup generateKeyboard2X2(String[] messages);
    void generateQuestionWithAnswer(Long chatId, String question, String[] messages);
    void handleCallbackQuery(Update update);
    void faqCommand(Update update);
    void parseQuestionCommand(Update update);
    boolean isInSession(Long userId);
    void generateQuestionsByHashCodeCommand(Update update);
    void beginTestCommand(Update update);
    boolean isAwaitingHashCode(Long userId);
    boolean clearAwaitingHashCode(Long chatId, Long userId);
    void saveHashCode(Update update, String text);
    void sendQuestion(String chatId, Long userId, ActiveSession session);
    void handleAnswer(Update update);
    void generateReport(Update update);
    boolean isAwaitingFile(Long userId);

    void handleDocument(Document document, Update update);
}
