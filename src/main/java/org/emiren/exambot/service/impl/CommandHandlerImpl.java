package org.emiren.exambot.service.impl;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.*;
import com.pengrad.telegrambot.model.message.MaybeInaccessibleMessage;
import com.pengrad.telegrambot.model.request.Keyboard;
import com.pengrad.telegrambot.model.request.ReplyKeyboardMarkup;
import com.pengrad.telegrambot.request.DeleteMessage;
import com.pengrad.telegrambot.request.GetFile;
import com.pengrad.telegrambot.request.SendDocument;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.response.GetFileResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.emiren.exambot.dto.ActiveSession;
import org.emiren.exambot.dto.UserDTO;
import org.emiren.exambot.model.Question;
import org.emiren.exambot.model.QuestionSet;
import org.emiren.exambot.model.Test;
import org.emiren.exambot.model.User;
import org.emiren.exambot.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@Slf4j
public class CommandHandlerImpl implements CommandHandler {

    private final SubmissionService submissionService;
    private final SheetService sheetService;

    private enum Role {USER, ADMIN }

    private final Map<String, Command> commands = new ConcurrentHashMap<>();
    private final Map<Long, Role> chatRoles = new ConcurrentHashMap<>();
    private final Map<Long, Boolean> awaitingHashCode = new ConcurrentHashMap<>();
    private final Map<Long, ActiveSession> activeSessions = new ConcurrentHashMap<>();
    private final Map<Long, Boolean> awaitingFile = new ConcurrentHashMap<>();
    private final Map<Long, Integer> lastQuestionMessageId = new ConcurrentHashMap<>();
    private final TelegramBot bot;
    private final Keyboard mainKeyboard;
    private final Keyboard adminKeyboard;
    private final String errorMessage;
    private final UserService userService;
    private final QuestionService questionService;
    private final String telegramToken;
    private final TestService testService;

    private static final String ENTER_HASHCODE_REPLY = """
                Введите студенческий билет...
            """;

    private static final String UNKNOWN_COMMAND_REPLY = """
                Неизвестная команда. Введите /help для вывода списка команд.
            """;

    private static final String FAQ_INSTRUCTION_REPLY = """
                Для того, чтобы начать введите студенческий билет в "Ввести студенческий билет"
                
                ВНИМАНИЕ: 
                1) Тест проходит только один раз 
                2) НЕЛЬЗЯ возвращаться на предыдущий вопрос. 
                3) Ответы будут в формате введите текст для ответа.
                4) Вводите только студенческий билет без лишнего иначе может не произойти сохранение и останетесь без баллов
                
                Проект неидеален, поэтому соблюдайте правила.
            """;

    @Autowired
    public CommandHandlerImpl(TelegramBot telegramBot, Keyboard mainMenuKeyboard, Keyboard adminMenuKeyboard, UserService userService, QuestionService questionService, SubmissionService submissionService, SheetService sheetService, String telegramToken, TestService testService) {
        this.bot = telegramBot;
        this.adminKeyboard = adminMenuKeyboard;
        this.questionService = questionService;
        this.telegramToken = telegramToken;
        this.testService = testService;
        log.info("telegramBot init success, {}", telegramBot.toString());
        this.mainKeyboard = mainMenuKeyboard;
        errorMessage = "Что-то пошло не так...\nНапишите инструкцию для воспроизведения проблемы и вышлите к @Emiren";
        this.userService = userService;

        commands.put("/start", this::startCommand);
        commands.put("/faq", this::faqCommand);
        commands.put("/add", this::parseQuestionCommand);
        commands.put("/hashcode", this::generateQuestionsByHashCodeCommand);
        commands.put("/begin", this::beginTestCommand);
        commands.put("/get", this::generateReport);
        this.submissionService = submissionService;
        this.sheetService = sheetService;
    }


    @Override

    public void startCommand(Update update) {
        Message message = update.message();
        String chatId = String.valueOf(message.chat().id());
        Long userId = message.from().id();
        log.info("Starting command handler for user {}", userId);
        log.info("Message: {}", update);
        UserDTO dto = userService.findByUserId(userId);
        Role role;
        if (dto == null) {
            User user = new User();
            user.setUserId(message.from().id());
            user.setFirstName(message.from().firstName());
            user.setLastName(message.from().lastName());
            user.setCreatedAt(LocalDateTime.now());
            userService.saveUser(user);
            role = Role.USER;
        } else {
            role = "ADMIN".equals(dto.getRole()) ? Role.ADMIN : Role.USER;
        }

        chatRoles.putIfAbsent(userId, role);
        String response = chatRoles.getOrDefault(userId, Role.USER) == Role.USER
                ? "Добро пожаловать!\nОбязательно прочитайте FAQ. \n\nНажимая на \"Начать тест\", вы подтверждаете, что прочитали информацию и не будете предъявлять претензий автору бота."
                : "Добро пожаловать!\nВам предоставлены функции:\n1)Закинуть файл (xlsx) с данными (вопрос, время).\n2) Получить отчёт.";
        log.info("User: {}", dto.toString());
        Keyboard keyboard = (chatRoles.getOrDefault(Long.valueOf(chatId), Role.USER) == Role.ADMIN) ? adminKeyboard : mainKeyboard;
        sendMessageWithKeyboard(chatId, response, keyboard);
    }

    @Override
    public void sendMessageWithKeyboard(String chatId, String response, Keyboard keyboard) {
        bot.execute(new SendMessage(chatId, response).replyMarkup(keyboard));
    }



    @Override
    public Message sendMessage(String chatId, String message) {
        if (!message.isEmpty()) {
            return bot.execute(new SendMessage(chatId, message)).message();
        } else {
            return bot.execute(new SendMessage(chatId, errorMessage)).message();
        }
    }

    @Override
    public void removeInlineKeyboard(Long chatId, Integer messageId, String newText) {
        if (chatId == null || messageId == null) {
            log.error("Chat ID or Message ID is null. Cannot remove inline keyboard.");
            return;
        }
        DeleteMessage deleteMessage =
                new DeleteMessage(chatId, messageId);

        log.info("removing inline keyboard");
        bot.execute(deleteMessage);
        log.info("Completed Deletion of message in removeInlineKeyboard ");

    }

    @Override
    public void handleCommand(String command, Update update) {
        Command cmd = commands.get(command);
        if (cmd != null && (update.message() != null || update.callbackQuery() != null)) {
            log.info("Data in cmd handleCommand: {}", update);
            cmd.execute(update);
        } else {
            Optional<Long> userId = Optional.ofNullable(update.message())
                    .map(msg -> msg.from().id())
                    .or(
                            () -> Optional.ofNullable(update.callbackQuery())
                                    .map(msg -> update.callbackQuery().from().id())
                    );
            // сделать. чтобы можно было закинуть mainKeyboard или админ в зависиости от статуса в chatRoles
            log.info("Data in handleCommand: {}", update.toString());
            Keyboard activeKeyboard = chatRoles.getOrDefault(userId.get(), Role.USER) == Role.ADMIN ? adminKeyboard : mainKeyboard;

            if (update.message() != null && update.message().chat() != null) {
                sendMessageWithKeyboard(String.valueOf(update.message().chat().id()), UNKNOWN_COMMAND_REPLY, activeKeyboard);
            } else if (update.callbackQuery() != null) {
                sendMessageWithKeyboard(String.valueOf(update.callbackQuery().maybeInaccessibleMessage().chat().id()), UNKNOWN_COMMAND_REPLY, activeKeyboard);
            }
        }
    }

    @Override
    public ReplyKeyboardMarkup generateKeyboard2X2(String[] messages) {
        if (messages.length != 4){
            log.info("Something went wrong with generating keyboards: {}", Arrays.toString(messages));
        }

        String[][] rows = IntStream.range(0,4)
                .mapToObj(i -> messages[i])
                .collect(Collectors.collectingAndThen(
                        Collectors.toList(),
                        list -> new String[][]{
                                {list.getFirst(), list.get(1)},
                                {list.get(2), list.getLast()}
                        }
                ));

        return new ReplyKeyboardMarkup(rows).resizeKeyboard(true);
    }

    @Override
    public void generateQuestionWithAnswer(Long chatId, String question, String[] messages) {
        ReplyKeyboardMarkup answerKeyboard = generateKeyboard2X2(messages);
        SendMessage message = new SendMessage(String.valueOf(chatId), question).replyMarkup(answerKeyboard);
        bot.execute(message);
    }

    @Override
    public void handleCallbackQuery(Update update) {
        CallbackQuery cq = update.callbackQuery();
        Integer messageId = getMessageIdFromCallback(cq);
        String command = getDataFromCallback(cq);
        Long chatId = getChatIdFromCallback(cq);
        try {
            log.info("chatId {}, message id {}", chatId, messageId);
            log.info("command {}", command);

            removeInlineKeyboard(chatId, messageId, command);
            handleCommand(command, update);
        } catch (Exception e) {
            log.error("Error in handleCallbackQuery: {}", e.getMessage());
        }
    }

    @Override //TODO сделать прием клавиатуры отдельным методом + отображать текущее студ.билет.
    public void faqCommand(Update update) {
        String chatId = null;
        Long userId = null;

        if (update.message() != null) {
            Message message = update.message();
            chatId = String.valueOf(message.chat().id());
            userId = message.from().id();
        } else if (update.callbackQuery() != null) {
            CallbackQuery callbackQuery = update.callbackQuery();
            log.info("callbackQuery {}", callbackQuery);
            MaybeInaccessibleMessage inaccessibleMessage = callbackQuery.maybeInaccessibleMessage();
            log.info("inaccessibleMessage {}", inaccessibleMessage);
            chatId = inaccessibleMessage.chat().id().toString();
            userId = callbackQuery.from().id();
        }
        log.info("chatId {}, userId {}", chatId, userId);
        if (chatId != null && userId != null) {
            Keyboard activeKeyboard = chatRoles.getOrDefault(userId, Role.USER) == Role.ADMIN ? adminKeyboard : mainKeyboard;
            sendMessageWithKeyboard(chatId, FAQ_INSTRUCTION_REPLY, activeKeyboard);
        }
    }

    @Override
    public void parseQuestionCommand(Update update) {
        CallbackQuery cq = update.callbackQuery();
        Long userId = cq.from().id();
        String chatId = getChatIdFromCallback(cq).toString();
        awaitingFile.put(userId, true);
        sendMessage(chatId, "Отправьте вместе файл (xlsx) и время начала теста и конца теста. \nНапример, 25.11.2025T19:20:00 - 25.11.2025T20:50:00, где первая комбинация отвечает за начало, вторая -- за конец теста; до символа T -- день dd.MM.yyyy, после -- время HH:mm:ss.");
    }

    @Override
    public void generateQuestionsByHashCodeCommand(Update update) {
        String chatId = null;
        Long userId = null;
        String hash = null;

        if (update.message() != null) {
            Message message = update.message();
            chatId = String.valueOf(message.chat().id());
            userId = message.from().id();
        } else if (update.callbackQuery() != null) {
            CallbackQuery callbackQuery = update.callbackQuery();
            log.info("callbackQuery {}", callbackQuery);
            MaybeInaccessibleMessage inaccessibleMessage = callbackQuery.maybeInaccessibleMessage();
            log.info("inaccessibleMessage {}", inaccessibleMessage);
            chatId = inaccessibleMessage.chat().id().toString();
            userId = callbackQuery.from().id();
        }

        if (chatId != null) {
            awaitingHashCode.put(userId, true);
            bot.execute(new SendMessage(chatId, ENTER_HASHCODE_REPLY));
        }
    }

    @Override
    public void beginTestCommand(Update update) {
        CallbackQuery cq = update.callbackQuery();
        Long chatId = getChatIdFromCallback(cq);
        Long userId = getUserIdFromCallback(cq);
        LocalDateTime now = LocalDateTime.now();

        List<Test> tests = testService.findAllTests();
        Optional<Test> testOpt = tests.stream()
                .filter(t -> !now.isBefore(t.getStartTime()) && !now.isAfter(t.getEndTime()))
                .findFirst();

        if (testOpt.isEmpty()) {
            Optional<Test> closestTest = tests.stream()
                    .min(Comparator.comparing(t -> {
                        if (now.isBefore(t.getStartTime())) {return Duration.between(now, t.getStartTime()).toMillis();}
                        else {return Duration.between(t.getEndTime(), now).toMillis();}
                    }));
                Keyboard keyboard = chatRoles.getOrDefault(userId, Role.USER) == Role.ADMIN ? adminKeyboard : mainKeyboard;

                if (closestTest.isPresent()) {
                    Test t = closestTest.get();
                    String msg = now.isBefore(t.getStartTime())
                            ? "Следующий тест начнется: " + t.getStartTime().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
                            : "Тест уже завершён: " + t.getEndTime().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
                    sendMessageWithKeyboard(String.valueOf(chatId), msg, keyboard);
                } else {
                    sendMessageWithKeyboard(String.valueOf(chatId), "Сейчас нет доступных тестов", keyboard);
                }
            return;
        }
        Test test = testOpt.get();

        QuestionSet qs = questionService.getQuestionSetByUserId(userId);

        if (qs == null || qs.getHashCode() == null) {
            sendMessageWithKeyboard(String.valueOf(chatId), "Вы не написали свой студенческий билет.", mainKeyboard);
            return;
        }

        qs = questionService.generateQuestionSetByHashCode(userId, qs.getHashCode(), test);

        if (Boolean.FALSE.equals(qs.getIsCompleted()) || qs.getIsCompleted() == null) {
            List<Long> qsIdx = qs.getQuestions()
                    .stream()
                    .map(Question::getQuestionId)
                    .toList();

            ActiveSession as = new ActiveSession(qs.getId(), qsIdx);
            activeSessions.put(userId, as);

            sendQuestion(String.valueOf(chatId), userId, as);
        } else {
            Keyboard keyboard = chatRoles.getOrDefault(userId, Role.USER) == Role.ADMIN ? adminKeyboard : mainKeyboard;
            sendMessageWithKeyboard(chatId.toString(), "Тест уже завершен", keyboard);
        }
    }

    @Override
    public boolean isInSession(Long userId){
        return activeSessions.containsKey(userId);
    }

    @Override
    public boolean isAwaitingHashCode(Long userId) {
        return awaitingHashCode.getOrDefault(userId, false);
    }

    public boolean isAwaitingFile(Long userId) {
        return awaitingFile.getOrDefault(userId, false);
    }

    @Override
    public void handleDocument(Document document, Update update) {
        Pattern timePattern = Pattern.compile("\\s*(\\d{2}\\.\\d{2}\\.\\d{4}T\\d{2}:\\d{2}:\\d{2})\\s*-\\s*(\\d{2}\\.\\d{2}\\.\\d{4}T\\d{2}:\\d{2}:\\d{2})"
        );
        Matcher timeMatcher = timePattern.matcher(update.message().caption());
        if (!timeMatcher.find()) {
            sendMessage(String.valueOf(update.message().chat().id()), "Неверный формат времени.");
            return;
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy'T'HH:mm:ss");

        LocalDateTime start = LocalDateTime.parse(timeMatcher.group(1), formatter);
        LocalDateTime end   = LocalDateTime.parse(timeMatcher.group(2), formatter);
        log.info("start time {}", start);
        log.info("end time {}", end);

        Test test = new Test();
        test.setStartTime(start);
        test.setEndTime(end);
        testService.saveTest(test);

        GetFile getFileRequest = new GetFile(document.fileId());
        GetFileResponse getFileResponse = bot.execute(getFileRequest);
        String filePath = getFileResponse.file().filePath();
        String url = "https://api.telegram.org/file/bot"+ telegramToken + "/"+filePath;

        try(BufferedInputStream bis = new BufferedInputStream(new URL(url).openStream());
            XSSFWorkbook wb = new XSSFWorkbook(bis)) {
            log.info("Openned XSSFWorkbook");
            for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                System.out.println("Sheet " + i + ": " + wb.getSheetName(i));
            }

            sheetService.readFile(wb, test);
        } catch (MalformedURLException e) {
            log.error(e.getMessage());
        } catch (IOException e) {
            log.error(e.getMessage());
        } finally {

        }

    }

    @Override
    public boolean clearAwaitingHashCode(Long chatId, Long userId) {
        boolean result = awaitingHashCode.remove(userId);
        Keyboard ak = chatRoles.getOrDefault(userId, Role.USER) == Role.ADMIN ? adminKeyboard : mainKeyboard;
        if (result) {
            sendMessageWithKeyboard(chatId.toString(), "Сохранение прошло успешно", ak);
        } else {
            sendMessageWithKeyboard(chatId.toString(), "Что-то пошло не так с сохранением...", ak);
        }
        return result;
    }



    @Override
    public void saveHashCode(Update update, String text) {
        log.info("Text in saveHashCode {}", text);
        Message message = update.message();
        Long chatId = message.chat().id();
        Long userId = message.from().id();

        Pattern pattern = Pattern.compile("[1-9]\\d{9}");
        Matcher matcher = pattern.matcher(text);
        String val = null;
        if (matcher.find()){
            val = matcher.group();
        }

        log.info("Matched hashcode {} in text {}", val, text);

        questionService.saveQuestionSetByHashCode(userId,val);

        boolean isCleared = clearAwaitingHashCode(chatId, userId);
    }

    @Override
    public void sendQuestion(String chatId, Long userId, ActiveSession session) {
        long qId = session.currentQuestionId();
        Question q = questionService.getQuestionById(qId);

        if (q == null) {
            log.error("Question {} not found for user {}", qId, userId);
            bot.execute(new SendMessage(chatId, "Вопрос не найден."));
        }

        session.setQuestionStartTimeStamp(System.currentTimeMillis());
        String question = "Вопрос №" + (qId+1) + "\n" + q.getQuestionText();
        Message sent = sendMessage(chatId, question);

        lastQuestionMessageId.put(userId, sent.messageId());
    }

    @Override
    public void handleAnswer(Update update) {
        Message message = update.message();
        Long chatId = message.chat().id();
        Long userId = message.from().id();
        ActiveSession session = activeSessions.get(userId);
        if (session == null) {
            startCommand(update);
            return;
        }

        Integer qMsgId = lastQuestionMessageId.get(userId);
        if (qMsgId != null) {
            bot.execute(new DeleteMessage(chatId, qMsgId));
        }

        bot.execute(new DeleteMessage(chatId, message.messageId()));

        long now = System.currentTimeMillis();
        long decisionMs = now - session.getQuestionStartTimeStamp();
        String answerText = message.text().trim();
        long qid = session.currentQuestionId();

        boolean flag = submissionService.saveSubmission(userId, session.getQuestionSetId(), qid, answerText, decisionMs);

        if (flag == true){
            if (session.hasNext()){

                session.advance();
                sendQuestion(String.valueOf(chatId), userId, session);
            } else {
                questionService.setIsCompleteToTrue(session.getQuestionSetId());
                activeSessions.remove(userId);
                Keyboard keyboard = chatRoles.getOrDefault(userId, Role.USER) == Role.ADMIN ? adminKeyboard : mainKeyboard;
                sendMessageWithKeyboard(String.valueOf(chatId), "Тест завершён.", keyboard);
            }
        }
    }

    @Override
    public void generateReport(Update update) {
        CallbackQuery callbackQuery = update.callbackQuery();
        Long chatId = getChatIdFromCallback(callbackQuery);
        Long userId = getUserIdFromCallback(callbackQuery);
        Workbook workbook = sheetService.generateReport();

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.write(out);
            workbook.close();
            byte[] bytes = out.toByteArray();
            SendDocument  sendDocument = new SendDocument(chatId.toString(), bytes).fileName("report" + LocalDateTime.now() + ".xlsx");
            bot.execute(sendDocument);
        } catch (IOException e) {
            log.error(e.getMessage());
        } finally {
            Keyboard keyboard = chatRoles.getOrDefault(userId, Role.USER) == Role.ADMIN ? adminKeyboard : mainKeyboard;
            sendMessageWithKeyboard(chatId.toString(), "", keyboard);
        }
    }

    private Long getUserIdFromCallback(CallbackQuery callbackQuery) {
        return callbackQuery.from().id();
    }

    private String getUsernameFromCallback(CallbackQuery callbackQuery) {
        return callbackQuery.from().username();
    }

    private Integer getMessageIdFromCallback(CallbackQuery callbackQuery) {
        return callbackQuery.maybeInaccessibleMessage().messageId();
    }

    private String getDataFromCallback(CallbackQuery callbackQuery) {
        return callbackQuery.data();
    }

    private Long getChatIdFromCallback(CallbackQuery callbackQuery) {
        return callbackQuery.maybeInaccessibleMessage().chat().id();
    }

    @FunctionalInterface
    public interface Command{
        void execute(Update update);
    }


}
