package org.emiren.exambot.service;

import com.pengrad.telegrambot.model.Update;

public interface TelegramBotService {

    void handleCallbackQuery(Update update);
    void handleUpdate(Update update);
    void setupMenuButtons();
}
