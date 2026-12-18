package org.example.ui;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

import java.util.ArrayList;
import java.util.List;

public class TelegramKeyboard {

    public static ReplyKeyboardMarkup getLanguage() {
        List<KeyboardRow> keyboardRows = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(new KeyboardButton("Русский/Russian"));
        row1.add(new KeyboardButton("Английский/English"));

        keyboardRows.add(row1);

        return ReplyKeyboardMarkup.builder()
                .keyboard(keyboardRows)
                .resizeKeyboard(true)
                .build();

    }

    public static ReplyKeyboardMarkup getMainMenu(long chatId) {
        List<KeyboardRow> keyboardRows = new ArrayList<>();

        KeyboardRow locationRow = new KeyboardRow();

        String locationtext = LanguageManager.getText(chatId, "weather_geo");
        KeyboardButton locationButton = new KeyboardButton(locationtext);

        locationButton.setRequestLocation(true);
        locationRow.add(locationButton);

        KeyboardRow mainRow = new KeyboardRow();
        mainRow.add(new KeyboardButton("/start"));
        mainRow.add(new KeyboardButton("/stats"));
        mainRow.add(new KeyboardButton("/forecast"));
        mainRow.add(new KeyboardButton("/help"));

        KeyboardRow exitRow = new KeyboardRow();
        exitRow.add(new KeyboardButton("/notify"));
        exitRow.add(new KeyboardButton("/exit"));

        keyboardRows.add(locationRow);
        keyboardRows.add(mainRow);
        keyboardRows.add(exitRow);

        return ReplyKeyboardMarkup.builder()
                .keyboard(keyboardRows)
                .resizeKeyboard(true)
                .build();
    }

    public static ReplyKeyboardMarkup getCityKeyboard(long chatId) {
        List<KeyboardRow> keyboardRows = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(new KeyboardButton(LanguageManager.getText(chatId, "city.moscow")));
        row1.add(new KeyboardButton(LanguageManager.getText(chatId, "city.saint_petersburg")));

        KeyboardRow row2 = new KeyboardRow();
        row2.add(new KeyboardButton(LanguageManager.getText(chatId, "city.ekaterinburg")));
        row2.add(new KeyboardButton(LanguageManager.getText(chatId, "city.kazan")));

        KeyboardRow row3 = new KeyboardRow();
        row3.add(new KeyboardButton(LanguageManager.getText(chatId, "button.back")));

        keyboardRows.add(row1);
        keyboardRows.add(row2);
        keyboardRows.add(row3);

        return ReplyKeyboardMarkup.builder()
                .keyboard(keyboardRows)
                .resizeKeyboard(true)
                .build();
    }

    public static ReplyKeyboardMarkup getDaysKeyboard(long chatId) {
        List<KeyboardRow> keyboardRows = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(new KeyboardButton("1"));
        row1.add(new KeyboardButton("2"));
        row1.add(new KeyboardButton("3"));

        KeyboardRow row2 = new KeyboardRow();
        row2.add(new KeyboardButton(LanguageManager.getText(chatId,"button.back")));

        keyboardRows.add(row1);
        keyboardRows.add(row2);

        return ReplyKeyboardMarkup.builder()
                .keyboard(keyboardRows)
                .resizeKeyboard(true)
                .build();
    }

    public static InlineKeyboardMarkup getNotificationModeKeyboard(long chatId) {
        return InlineKeyboardMarkup.builder()
                .keyboard(List.of(
                        new InlineKeyboardRow(
                                inlineBtn(LanguageManager.getText(chatId, "test_15"), "notify:test"),
                                inlineBtn(LanguageManager.getText(chatId, "test_1"),"notify:in_1h")
                        ),
                        new InlineKeyboardRow(
                                inlineBtn(LanguageManager.getText(chatId, "test_t"), "notify:mode:today"),
                                inlineBtn(LanguageManager.getText(chatId, "test_tw"), "notify:mode:tomorrow")
                        ),
                        new InlineKeyboardRow(
                                inlineBtn(LanguageManager.getText(chatId, "test_ed"), "notify:mode:daily")
                        ),
                        new InlineKeyboardRow(
                                inlineBtn(LanguageManager.getText(chatId, "disa"), "notify:cancel")
                        )
                ))
                .build();
    }

    public static InlineKeyboardMarkup getNotificationTimeKeyboard(long chatId, String mode) {
        return InlineKeyboardMarkup.builder()
                .keyboard(List.of(
                        new InlineKeyboardRow(
                                timeBtn(mode, "07:00"),
                                timeBtn(mode, "08:00"),
                                timeBtn(mode, "09:00")
                        ),
                        new InlineKeyboardRow(
                                timeBtn(mode, "12:00"),
                                timeBtn(mode, "15:00"),
                                timeBtn(mode, "18:00")
                        ),
                        new InlineKeyboardRow(
                                timeBtn(mode, "19:00"),
                                timeBtn(mode, "21:00"),
                                timeBtn(mode, "22:00")
                        ),
                        new InlineKeyboardRow(
                                inlineBtn(LanguageManager.getText(chatId, "button.back"), "notify:back")
                        )
                ))
                .build();
    }

    private static InlineKeyboardButton timeBtn(String mode, String time) {
        return inlineBtn(time, "notify:set:" + mode + ":" + time);
    }

    private static InlineKeyboardButton inlineBtn(String text, String callbackData) {
        return InlineKeyboardButton.builder()
                .text(text)
                .callbackData(callbackData)
                .build();
    }
}
