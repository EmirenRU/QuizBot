package org.emiren.exambot.config;

import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.model.request.InlineKeyboardButton;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.model.request.Keyboard;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class TelegramBotConfigAndProps {

    @Bean
    public Keyboard mainMenuKeyboard(){
        return new InlineKeyboardMarkup(
                new InlineKeyboardButton("Начать тест").callbackData("/begin")
        ).addRow(
                new InlineKeyboardButton("Ввести студенческий билет").callbackData("/hashcode")
        ).addRow(
            new InlineKeyboardButton("FAQ").callbackData("/faq")
        );
    }

    @Bean
    public Keyboard adminMenuKeyboard(){
        return new InlineKeyboardMarkup(


        ).addRow(
                new InlineKeyboardButton("FAQ").callbackData("/faq")
        ).addRow(
                new InlineKeyboardButton("Добавить вопросы в базу данных и сгенерировать коллекцию (csv, xslx)").callbackData("/add")
        ).addRow(
                new InlineKeyboardButton("Получить результаты пользователей").callbackData("/get")
        );
    }

    @Bean
    public List<BotCommand> menuCommands() {
        List<BotCommand> commands = new ArrayList<>();
        commands.add(new BotCommand("/start", "Инициализировать бота"));
        return commands;
    }

}
