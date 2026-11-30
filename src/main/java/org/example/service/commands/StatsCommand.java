package org.example.service.commands;

import org.example.model.WeatherObjects.WeatherDTO;
import org.example.service.weather.ChartService;
import org.example.service.weather.GetWeatherWithApi;
import org.example.service.weather.WeatherService;
import org.example.ui.LanguageManager;
import org.example.ui.ConsoleCommandUI;
import org.example.ui.WeatherUI;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;

public class StatsCommand implements CommandExecute {
    @Override
    public boolean match(String input) {
        return input.equalsIgnoreCase("/stats");
    }

    @Override
    public String execute(String arguments,Long chatId) {
        if (arguments.isEmpty()) {
            return ConsoleCommandUI.InputCity(chatId);
        }

        String encodedQuery = URLEncoder.encode(arguments, StandardCharsets.UTF_8).replace("%2C", ",");
        WeatherDTO dto = WeatherService.CreateDTO(GetWeatherWithApi.GetWeatherInfo(encodedQuery, 1, chatId), chatId);

        WeatherUI weather = new WeatherUI(dto);
        String textResult = weather.toLocalzedString(chatId);

        String label = LanguageManager.getText(chatId, "chart.temp.label");
        String title = MessageFormat.format(LanguageManager.getText(chatId, "chart.stats.title"), dto.city());
        String chartUrl = ChartService.buildSingleDayChartUrl(dto, label, title);

        return "CHART|" + chartUrl + "|" + textResult;
    }
}