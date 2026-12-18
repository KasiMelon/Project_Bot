package org.example.service.telegram;

import org.example.service.commands.BotController;
import org.example.ui.ConsoleCommandUI;
import org.example.ui.LanguageManager;
import org.example.ui.TelegramKeyboard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.text.MessageFormat;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TelegramBot implements LongPollingSingleThreadUpdateConsumer {

    private static final Logger logger = LoggerFactory.getLogger(TelegramBot.class);

    private final TelegramClient telegramClient;
    private final BotController botController;
    private final NotificationSchedulerService notificationSchedulerService;

    private final Map<Long, String> userStates = new ConcurrentHashMap<>();
    private final Map<Long, String> tempForecastDays = new ConcurrentHashMap<>();
    private final Map<Long, String> tempNotifyCity = new ConcurrentHashMap<>();

    public TelegramBot(String botToken) {
        this.telegramClient = new OkHttpTelegramClient(botToken);
        this.botController = new BotController();
        this.notificationSchedulerService = new NotificationSchedulerService(
                this::sendNotificationMessage,
                ZoneId.of("Asia/Yekaterinburg")
        );
    }

    private void sendNotificationMessage(Long chatId, String text) {
        sendDirectMessage(chatId, text, TelegramKeyboard.getMainMenu(chatId));
    }

    @Override
    public void consume(Update update) {
        if (update.hasCallbackQuery()) {
            handleCallbackQuery(update.getCallbackQuery());
            return;
        }
        if (update.hasMessage()) {

            long chatId = update.getMessage().getChatId();
            String responseText = null;

            if (update.getMessage().hasText()) {

                String messageText = update.getMessage().getText();

                if (messageText.equals("/start")) {
                    tempForecastDays.remove(chatId);
                    tempNotifyCity.remove(chatId);
                    userStates.put(chatId, "WAITING_FOR_LANGUAGE");

                    sendDirectMessage(chatId, "Выберите язык / Choose your language:", TelegramKeyboard.getLanguage());
                    return;

                } else if ("WAITING_FOR_LANGUAGE".equals(userStates.get(chatId))) {
                    if (messageText.equals("Русский/Russian")) {
                        LanguageManager.setUserLanguage(chatId, "ru");
                    } else if (messageText.equals("Английский/English")) {
                        LanguageManager.setUserLanguage(chatId, "en");
                    } else {
                        sendDirectMessage(chatId, "Используйте кнопки ниже / Use the buttons below:", TelegramKeyboard.getLanguage());
                        return;
                    }

                    userStates.remove(chatId);
                    messageText = "/start";

                } else if (messageText.equals(LanguageManager.getText(chatId, "button.back"))) {
                    userStates.remove(chatId);
                    tempForecastDays.remove(chatId);
                    tempNotifyCity.remove(chatId);
                    messageText = "/start";

                } else if (messageText.equals("/notify")) {
                    userStates.put(chatId, "WAITING_CITY_FOR_NOTIFY");
                    sendDirectMessage(chatId, ConsoleCommandUI.InputCity(chatId), TelegramKeyboard.getCityKeyboard(chatId));
                    return;

                } else if ("WAITING_CITY_FOR_NOTIFY".equals(userStates.get(chatId))) {
                    tempNotifyCity.put(chatId, messageText);
                    userStates.remove(chatId);

                    sendDirectMessage(chatId, "запомнил " + messageText, TelegramKeyboard.getMainMenu(chatId));
                    sendDirectMessage(chatId, LanguageManager.getText(chatId, "no"), TelegramKeyboard.getNotificationModeKeyboard(chatId));
                    return;

                } else if ("WAITING_CITY_FOR_STATS".equals(userStates.get(chatId))) {
                    messageText = "/stats " + messageText;
                    userStates.remove(chatId);

                } else if ("WAITING_DAYS_FOR_FORECAST".equals(userStates.get(chatId))) {
                    tempForecastDays.put(chatId, messageText);
                    userStates.put(chatId, "WAITING_CITY_FOR_FORECAST");

                    sendDirectMessage(chatId, LanguageManager.getText(chatId, "button.city"), TelegramKeyboard.getCityKeyboard(chatId));
                    return;

                } else if ("WAITING_CITY_FOR_FORECAST".equals(userStates.get(chatId))) {
                    String days = tempForecastDays.getOrDefault(chatId, "1");
                    messageText = "/forecast " + messageText + " " + days;

                    userStates.remove(chatId);
                    tempForecastDays.remove(chatId);
                }

                responseText = botController.handleUserChoice(chatId, messageText);

            } else if (update.getMessage().hasLocation()) {

                userStates.remove(chatId);
                double lat = update.getMessage().getLocation().getLatitude();
                double lon = update.getMessage().getLocation().getLongitude();

                String coordinates = lat + "," + lon;
                logger.info("получены координаты");
                responseText = botController.handleUserChoice(chatId, "/stats " + coordinates);
            }

            if (responseText != null) {
                if (responseText.startsWith("CHART|")) {
                    String[] parts = responseText.split("\\|", 3);
                    String chartUrl = parts[1];
                    String captionText = parts[2];

                    if (captionText.length() > 1024) {
                        captionText = captionText.substring(0, 1020) + "...";
                    }

                    SendPhoto sendPhoto = SendPhoto.builder()
                            .chatId(chatId)
                            .photo(new InputFile(chartUrl))
                            .caption(captionText)
                            .replyMarkup(TelegramKeyboard.getMainMenu(chatId))
                            .build();

                    try {
                        telegramClient.execute(sendPhoto);
                    } catch (TelegramApiException e) {
                        logger.error("Ошибка отправки графика погоды", e);
                    }
                    return;
                }

                SendMessage.SendMessageBuilder messageBuilder = SendMessage.builder()
                        .chatId(chatId)
                        .text(responseText);

                if (responseText.equals(ConsoleCommandUI.InputCity(chatId))) {
                    messageBuilder.replyMarkup(TelegramKeyboard.getCityKeyboard(chatId));
                    userStates.put(chatId, "WAITING_CITY_FOR_STATS");

                } else if (responseText.equals(ConsoleCommandUI.InputCityAndDays(chatId))) {
                    messageBuilder.text(LanguageManager.getText(chatId, "button.forecast"));
                    messageBuilder.replyMarkup(TelegramKeyboard.getDaysKeyboard(chatId));
                    userStates.put(chatId, "WAITING_DAYS_FOR_FORECAST");

                } else {
                    messageBuilder.replyMarkup(TelegramKeyboard.getMainMenu(chatId));
                }

                try {
                    telegramClient.execute(messageBuilder.build());
                } catch (TelegramApiException e) {
                    logger.error("Ошибка отправки сообщения", e);
                }
            }
        }
    }

    private void handleCallbackQuery(CallbackQuery callbackQuery) {
        String data = callbackQuery.getData();
        long chatId = callbackQuery.getMessage().getChatId();
        int messageId = callbackQuery.getMessage().getMessageId();

        try {
            telegramClient.execute(AnswerCallbackQuery.builder()
                    .callbackQueryId(callbackQuery.getId())
                    .build());
        } catch (TelegramApiException e) {
            logger.error("Ошибка AnswerCallbackQuery", e);
        }

        if (!data.startsWith("notify:")) {
            return;
        }

        String city = tempNotifyCity.get(chatId);

        if (data.equals("notify:cancel")) {
            boolean canceled = notificationSchedulerService.cancelNotification(chatId);
            String key = canceled ? "notify.canceled" : "notify.no_active";
            editInlineMessage(chatId, messageId, LanguageManager.getText(chatId, key), null);
            return;
        }

        if (city == null) {
            editInlineMessage(chatId, messageId, LanguageManager.getText(chatId, "notify.no_city"), null);
            return;
        }

        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("Asia/Yekaterinburg"));

        if (data.equals("notify:test")) {
            String time = notificationSchedulerService.scheduleOnce(chatId, city, now.plusSeconds(15));
            String msg = MessageFormat.format(LanguageManager.getText(chatId, "notify.test.scheduled"), city, time);
            editInlineMessage(chatId, messageId, msg, null);
            return;
        }

        if (data.equals("notify:in_1h")) {
            String time = notificationSchedulerService.scheduleOnce(chatId, city, now.plusHours(1));
            String msg = MessageFormat.format(LanguageManager.getText(chatId, "notify.reminder.scheduled"), city, time);
            editInlineMessage(chatId, messageId, msg, null);
            return;
        }

        if (data.equals("notify:back")) {
            String msg = MessageFormat.format(LanguageManager.getText(chatId, "notify.choose_mode"), city);
            editInlineMessage(chatId, messageId, msg, TelegramKeyboard.getNotificationModeKeyboard(chatId));
            return;
        }

        if (data.startsWith("notify:mode:")) {
            String mode = data.substring("notify:mode:".length());
            String msg = LanguageManager.getText(chatId, "notify.select_time");
            editInlineMessage(chatId, messageId, msg, TelegramKeyboard.getNotificationTimeKeyboard(chatId, mode));
            return;
        }

        if (data.startsWith("notify:set:")) {
            String[] parts = data.split(":");
            String mode = parts[2];
            LocalTime targetTime = LocalTime.of(Integer.parseInt(parts[3]), Integer.parseInt(parts[4]));
            ZonedDateTime targetDateTime = now.with(targetTime).withSecond(0).withNano(0);

            if (mode.equals("tomorrow")) {
                targetDateTime = targetDateTime.plusDays(1);
            } else if (!targetDateTime.isAfter(now)) {
                if (mode.equals("today")) {
                    String msg = LanguageManager.getText(chatId, "notify.time_passed");
                    editInlineMessage(chatId, messageId, msg, TelegramKeyboard.getNotificationTimeKeyboard(chatId, mode));
                    return;
                }
                targetDateTime = targetDateTime.plusDays(1);
            }

            if (mode.equals("daily")) {
                String scheduledAt = notificationSchedulerService.scheduleDaily(chatId, city, targetDateTime);
                String msg = MessageFormat.format(LanguageManager.getText(chatId, "notify.daily.scheduled"), city, scheduledAt);
                editInlineMessage(chatId, messageId, msg, null);
            } else {
                String scheduledAt = notificationSchedulerService.scheduleOnce(chatId, city, targetDateTime);
                String msg = MessageFormat.format(LanguageManager.getText(chatId, "notify.once.scheduled"), city, scheduledAt);
                editInlineMessage(chatId, messageId, msg, null);
            }
        }
    }

    public void shutdown() {
        notificationSchedulerService.shutdown();
    }

    private void editInlineMessage(long chatId, int messageId, String text, InlineKeyboardMarkup markup) {
        try {
            telegramClient.execute(EditMessageText.builder()
                    .chatId(chatId)
                    .messageId(messageId)
                    .text(text)
                    .replyMarkup(markup)
                    .build());
        } catch (TelegramApiException e) {
            logger.error("Ошибка редактирования сообщения", e);
        }
    }

    private void sendDirectMessage(long chatId, String text, ReplyKeyboard keyboard) {
        try {
            telegramClient.execute(SendMessage.builder()
                    .chatId(chatId)
                    .text(text)
                    .replyMarkup(keyboard)
                    .build());
        } catch (TelegramApiException e) {
            logger.error("Ошибка отправки сообщения", e);
        }
    }
}
