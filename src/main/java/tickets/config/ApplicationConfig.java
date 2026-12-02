package tickets.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Загружает и проверяет конфигурацию приложения.
 */
public final class ApplicationConfig {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(ApplicationConfig.class);

    private final String environment;
    private final int availableTickets;
    private final int maxTicketsPerOrder;
    private final boolean cancellationEnabled;

    private ApplicationConfig(
            String environment,
            int availableTickets,
            int maxTicketsPerOrder,
            boolean cancellationEnabled) {

        this.environment = environment;
        this.availableTickets = availableTickets;
        this.maxTicketsPerOrder = maxTicketsPerOrder;
        this.cancellationEnabled = cancellationEnabled;
    }

    /**
     * Загружает конфигурацию по пути из параметра запуска
     * или переменной окружения.
     */
    public static ApplicationConfig load() {
        String configPath = System.getProperty("app.config");

        if (configPath == null || configPath.isBlank()) {
            configPath = System.getenv("APP_CONFIG");
        }

        if (configPath == null || configPath.isBlank()) {
            throw new IllegalStateException(
                    "Не указан путь к конфигурации. "
                            + "Используйте -Dapp.config или APP_CONFIG."
            );
        }

        return load(Path.of(configPath));
    }

    /**
     * Загружает конфигурацию из указанного файла.
     */
    public static ApplicationConfig load(Path path) {
        Properties properties = new Properties();

        if (path == null || !Files.exists(path)) {
            throw new IllegalArgumentException(
                    "Файл конфигурации не найден: " + path
            );
        }

        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Не удалось прочитать файл конфигурации: " + path,
                    exception
            );
        }

        String environment = getRequiredProperty(
                properties, "app.environment");

        if (!environment.equals("dev") && !environment.equals("test")) {
            throw new IllegalArgumentException(
                    "Неподдерживаемое окружение: " + environment
            );
        }

        int availableTickets = getRequiredInteger(
                properties, "ticket.available.count");

        int maxTicketsPerOrder = getRequiredInteger(
                properties, "ticket.order.max");

        boolean cancellationEnabled = getRequiredBoolean(
                properties, "ticket.cancellation.enabled");

        if (availableTickets <= 0) {
            throw new IllegalArgumentException(
                    "Количество доступных билетов должно быть больше нуля."
            );
        }

        if (maxTicketsPerOrder <= 0) {
            throw new IllegalArgumentException(
                    "Лимит билетов в одном заказе должен быть больше нуля."
            );
        }

        if (maxTicketsPerOrder > availableTickets) {
            throw new IllegalArgumentException(
                    "Лимит заказа не может превышать количество доступных билетов."
            );
        }

        LOGGER.info("Загружена конфигурация окружения: {}", environment);
        LOGGER.info("Количество доступных билетов: {}", availableTickets);
        LOGGER.info("Максимум билетов в заказе: {}", maxTicketsPerOrder);
        LOGGER.info("Отмена заказов разрешена: {}", cancellationEnabled);

        return new ApplicationConfig(
                environment,
                availableTickets,
                maxTicketsPerOrder,
                cancellationEnabled
        );
    }

    private static String getRequiredProperty(
            Properties properties,
            String key) {

        String value = properties.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Отсутствует обязательный параметр: " + key
            );
        }

        return value.trim();
    }

    private static int getRequiredInteger(
            Properties properties,
            String key) {

        String value = getRequiredProperty(properties, key);

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Параметр " + key + " должен содержать целое число.",
                    exception
            );
        }
    }

    private static boolean getRequiredBoolean(
            Properties properties,
            String key) {

        String value = getRequiredProperty(properties, key);

        if (!value.equalsIgnoreCase("true")
                && !value.equalsIgnoreCase("false")) {
            throw new IllegalArgumentException(
                    "Параметр " + key + " должен иметь значение true или false."
            );
        }

        return Boolean.parseBoolean(value);
    }

    public String getEnvironment() {
        return environment;
    }

    public int getAvailableTickets() {
        return availableTickets;
    }

    public int getMaxTicketsPerOrder() {
        return maxTicketsPerOrder;
    }

    public boolean isCancellationEnabled() {
        return cancellationEnabled;
    }
}