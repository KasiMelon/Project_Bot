package org.example.service.weather;

import org.example.model.WeatherObjects.WeatherDTO;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class ChartService {

    private static final String QUICKCHART_BASE_URL = "https://quickchart.io/chart";

    public static String buildSingleDayChartUrl(WeatherDTO dto, String datasetLabel, String chartTitle) {
        return buildForecastChartUrl(List.of(dto), datasetLabel, chartTitle);
    }

    public static String buildForecastChartUrl(List<WeatherDTO> forecastList, String datasetLabel, String chartTitle) {
        List<String> labels = new ArrayList<>();
        List<Double> temperatures = new ArrayList<>();

        boolean isMultiDay = forecastList.size() > 1;
        int indexStep = isMultiDay ? 2 : 1;

        for (WeatherDTO dto : forecastList) {
            String shortDate = formatShortDate(dto.date());
            List<String> dayTimes = dto.timeLabels();
            List<Double> dayTemps = dto.hourlyTemps();

            for (int i = 0; i < dayTemps.size(); i += indexStep) {
                String time = dayTimes.get(i);
                String label = isMultiDay ? (shortDate + " " + time) : time;

                labels.add(label);
                temperatures.add(dayTemps.get(i));
            }
        }
        JSONObject dataset = new JSONObject()
                .put("label", datasetLabel)
                .put("data", new JSONArray(temperatures))
                .put("borderColor", "rgb(54, 162, 235)")
                .put("backgroundColor", "rgba(54, 162,235, 0.2)")
                .put("fill", true)
                .put("tension", 0.35)
                .put("pointRadius", 4);

        JSONObject data = new JSONObject()
                .put("labels", new JSONArray(labels))
                .put("datasets", new JSONArray().put(dataset));

        JSONObject options = new JSONObject()
                .put("title", new JSONObject()
                        .put("display", true)
                        .put("text", chartTitle));

        JSONObject chartConfig = new JSONObject()
                .put("type", "line")
                .put("data", data)
                .put("options", options);

        String encodedConfig = URLEncoder.encode(chartConfig.toString(), StandardCharsets.UTF_8).replace("+", "%20");
        return QUICKCHART_BASE_URL + "?w=650&h=350&bkg=white&c=" + encodedConfig;
    }

    private static String formatShortDate(String isoDate) {
        if (isoDate != null && isoDate.length() >= 10) {
            return isoDate.substring(8, 10) + "." + isoDate.substring(5, 7);
        }
        return isoDate != null ? isoDate : "";
    }
}