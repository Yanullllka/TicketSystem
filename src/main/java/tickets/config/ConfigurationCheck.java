package tickets.config;

/**
 * Проверяет загрузку конфигурации приложения в выбранном окружении.
 */
public final class ConfigurationCheck {

    private ConfigurationCheck() {
    }

    /**
     * Загружает конфигурацию и проверяет доступность секрета отмены.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        ApplicationConfig config = ApplicationConfig.load();

        String expectedEnvironment = System.getenv("APP_ENV");

        if (expectedEnvironment != null
                && !expectedEnvironment.equals(config.getEnvironment())) {
            throw new IllegalStateException(
                    "Выбранное окружение не совпадает с загруженной конфигурацией."
            );
        }

        String cancellationSecret = System.getenv("CANCELLATION_SECRET");

        if (cancellationSecret == null || cancellationSecret.isBlank()) {
            throw new IllegalStateException(
                    "Секрет отмены не передан приложению."
            );
        }

        System.out.println("Configuration successfully loaded.");
        System.out.println("Environment: " + config.getEnvironment());
        System.out.println("Available tickets: " + config.getAvailableTickets());
        System.out.println("Maximum tickets per order: "
                + config.getMaxTicketsPerOrder());
        System.out.println("Cancellation enabled: "
                + config.isCancellationEnabled());
        System.out.println("Cancellation secret is available.");
    }
}