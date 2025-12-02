    package org.emiren.exambot.service.impl;

    import com.pengrad.telegrambot.TelegramBot;
    import com.pengrad.telegrambot.UpdatesListener;
    import com.pengrad.telegrambot.model.BotCommand;
    import com.pengrad.telegrambot.model.Document;
    import com.pengrad.telegrambot.model.Message;
    import com.pengrad.telegrambot.model.Update;
    import com.pengrad.telegrambot.request.SendMessage;
    import com.pengrad.telegrambot.request.SetMyCommands;
    import jakarta.annotation.PostConstruct;
    import lombok.extern.slf4j.Slf4j;
    import org.emiren.exambot.service.CommandHandler;
    import org.emiren.exambot.service.TelegramBotService;
    import org.springframework.stereotype.Service;

    import java.util.List;

    @Service
    @Slf4j
    public class TelegramBotServiceImpl implements TelegramBotService {
        private final TelegramBot bot;
        private final CommandHandler commandHandler;
        private final List<BotCommand>  botCommands;


        public TelegramBotServiceImpl(TelegramBot telegramBot,
                                      CommandHandler commandHandler,
                                      List<BotCommand> botCommands) {
            this.bot = telegramBot;
            this.commandHandler = commandHandler;
            this.botCommands = botCommands;
        }

        @PostConstruct
        public void init(){
            bot.setUpdatesListener(updates -> {
                updates.forEach(update -> {
                    try {
                        if (update.callbackQuery() != null ){
                            handleCallbackQuery(update);
                        } else if (update.message() != null){
                            handleUpdate(update);
                        }
                    } catch (Exception e) {
                        log.warn("Update {} failed with error", update.callbackQuery(), e);
                        if (update.message() != null){
                            bot.execute(new SendMessage(String.valueOf(update.message().chat().id()), "Что-то пошло не так..."));
                        }
                    }
                });
                return UpdatesListener.CONFIRMED_UPDATES_ALL;
            });
            setupMenuButtons();
        }

        @Override
        public void handleCallbackQuery(Update update) {
            commandHandler.handleCallbackQuery(update);
        }

        @Override
        public void handleUpdate(Update update) {
            Message message = update.message();
            if (message == null) return;

            if (message.document() != null) {
                log.info("Am I here?");
                boolean flag = commandHandler.isAwaitingFile(message.from().id());
                log.info(String.valueOf(flag));
                if (flag) {
                    log.info("DATA IN FILE AWAITING: {}", message);
                    Document document = message.document();
                    String fileName = document.fileName();
                    log.info(fileName);
                    if (fileName != null && fileName.toLowerCase().endsWith(".xlsx")) {
                        commandHandler.handleDocument(document, update);
                    } else {
                        commandHandler.sendMessage(String.valueOf(message.chat().id()),
                                "Неверный формат файла. Пожалуйста, загрузите XLSX.");
                    }
                }
            }

            if ( message.text() != null) {
                String text = message.text();
                String command = text.split(" ")[0];
                if (commandHandler.isInSession(message.from().id())){
                    commandHandler.handleAnswer(update);
                } else if (commandHandler.isAwaitingHashCode(message.from().id())){
                    if (text.matches("^[1-9][0-9]{9}$")){
                        log.info("Text in awaiting: {}", text);
                        commandHandler.saveHashCode(update, text);

                    } else {
                        commandHandler.sendMessage(String.valueOf(message.chat().id()), "Неверный формат. Введите 10 цифр, первая не 0.");
                    }
                } else {
                    commandHandler.handleCommand(command, update);
                }
            }
        }

        @Override
        public void setupMenuButtons() {
            bot.execute(new SetMyCommands(botCommands.toArray(new BotCommand[0])));
        }
    }
