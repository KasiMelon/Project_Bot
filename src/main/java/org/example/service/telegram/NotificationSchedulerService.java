package org.example.service.telegram;
import org.example.model.WeatherObjects.WeatherDTO;
import org.example.service.weather.GetWeatherWithApi;
import org.example.service.weather.WeatherService;
import org.example.ui.LanguageManager;
import org.example.ui.WeatherUI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

public class NotificationSchedulerService {
    private static final Logger log = LoggerFactory.getLogger(NotificationSchedulerService.class);
    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    private final Map<Long, ScheduledFuture<?>> activeTasks = new ConcurrentHashMap<>();

    private final BiConsumer<Long, String> messageSender;
    private final ZoneId zoneId;

    public NotificationSchedulerService(BiConsumer<Long, String> messageSender, ZoneId zoneId) {
        this.messageSender = messageSender;
        this.zoneId = zoneId;
    }

    public String scheduleOnce(long chatId, String city, ZonedDateTime targetDateTime) {
        cancelNotification(chatId);

        ZonedDateTime now = ZonedDateTime.now(zoneId);
        long delayMillis = Duration.between(now, targetDateTime).toMillis();

        if(delayMillis <= 0) {
            throw new IllegalArgumentException("Указанное время уже прошло");
        }

        Runnable task = () -> {
            try {
                String weatherText = fetchFormattedWeather(chatId, city);
                String header = LanguageManager.getText(chatId, "weatherReminder");
                messageSender.accept(chatId, header + weatherText);
            } catch (Exception e) {
                log.error("Ошибка при тправке разового сообщения");
            } finally {
                 activeTasks.remove(chatId);
            }
        };

        ScheduledFuture<?> future = scheduler.schedule(task, delayMillis, TimeUnit.MILLISECONDS);
        activeTasks.put(chatId, future);

        return targetDateTime.format(DISPLAY_FORMATTER);

    }

    public String scheduleDaily(long chatId, String city, ZonedDateTime firstRunDateTime) {
        cancelNotification(chatId);

        ZonedDateTime now = ZonedDateTime.now(zoneId);
        long initialDellayMillis = Duration.between(now, firstRunDateTime).toMillis();
        long periodMillis = TimeUnit.DAYS.toMillis(1);

        if (initialDellayMillis <= 0) {
            throw new IllegalArgumentException("Указанное время уже прошло");
        }

        Runnable task = () -> {
            try {
                String weatherText = fetchFormattedWeather(chatId, city);
                String header = LanguageManager.getText(chatId, "weatherReminder");
                messageSender.accept(chatId, header + weatherText);
            } catch (Exception e) {
                log.error("Ошибка при ежедневной отправке");
            }
        };

        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(
                task,
                initialDellayMillis,
                periodMillis,
                TimeUnit.MILLISECONDS
        );
        activeTasks.put(chatId, future);

        return firstRunDateTime.format(DISPLAY_FORMATTER);

    }

    private String fetchFormattedWeather(long chatId, String city) {
        String encodedCity = URLEncoder.encode(city, StandardCharsets.UTF_8).replace("%2C", ",");
        var response = GetWeatherWithApi.GetWeatherInfo(encodedCity, 1, chatId);
        WeatherDTO dto = WeatherService.CreateDTO(response, chatId);
        return new WeatherUI(dto).toLocalzedString(chatId);
    }

    public boolean cancelNotification(long chatId) {
        ScheduledFuture<?> existing = activeTasks.remove(chatId);
        if(existing != null && !existing.isDone()) {
            existing.cancel(false);
            return true;
        }
        return false;
    }

    public void shutdown() {
        scheduler.shutdown();
        try {
            if(!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch(InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
