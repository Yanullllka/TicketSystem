package tickets.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Проверяет загрузку и валидацию конфигурации приложения.
 */
class ApplicationConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldLoadDevConfiguration() throws IOException {
        Path configFile = createConfig(
                "app.environment=dev\n"
                        + "ticket.available.count=5\n"
                        + "ticket.order.max=2\n"
                        + "ticket.cancellation.enabled=true\n"
        );

        ApplicationConfig config = ApplicationConfig.load(configFile);

        assertEquals("dev", config.getEnvironment());
        assertEquals(5, config.getAvailableTickets());
        assertEquals(2, config.getMaxTicketsPerOrder());
        assertTrue(config.isCancellationEnabled());
    }

    @Test
    void shouldLoadTestConfiguration() throws IOException {
        Path configFile = createConfig(
                "app.environment=test\n"
                        + "ticket.available.count=20\n"
                        + "ticket.order.max=5\n"
                        + "ticket.cancellation.enabled=false\n"
        );

        ApplicationConfig config = ApplicationConfig.load(configFile);

        assertEquals("test", config.getEnvironment());
        assertEquals(20, config.getAvailableTickets());
        assertEquals(5, config.getMaxTicketsPerOrder());
        assertFalse(config.isCancellationEnabled());
    }

    @Test
    void shouldRejectMissingRequiredParameter() throws IOException {
        Path configFile = createConfig(
                "app.environment=dev\n"
                        + "ticket.order.max=2\n"
                        + "ticket.cancellation.enabled=true\n"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(configFile)
        );
    }

    @Test
    void shouldRejectNonNumericTicketCount() throws IOException {
        Path configFile = createConfig(
                "app.environment=dev\n"
                        + "ticket.available.count=abc\n"
                        + "ticket.order.max=2\n"
                        + "ticket.cancellation.enabled=true\n"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(configFile)
        );
    }

    @Test
    void shouldRejectNegativeTicketCount() throws IOException {
        Path configFile = createConfig(
                "app.environment=dev\n"
                        + "ticket.available.count=-5\n"
                        + "ticket.order.max=2\n"
                        + "ticket.cancellation.enabled=true\n"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(configFile)
        );
    }

    @Test
    void shouldRejectZeroOrderLimit() throws IOException {
        Path configFile = createConfig(
                "app.environment=dev\n"
                        + "ticket.available.count=5\n"
                        + "ticket.order.max=0\n"
                        + "ticket.cancellation.enabled=true\n"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(configFile)
        );
    }

    @Test
    void shouldRejectUnsupportedEnvironment() throws IOException {
        Path configFile = createConfig(
                "app.environment=production\n"
                        + "ticket.available.count=5\n"
                        + "ticket.order.max=2\n"
                        + "ticket.cancellation.enabled=true\n"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(configFile)
        );
    }

    @Test
    void shouldRejectMissingConfigurationFile() {
        Path configFile = tempDir.resolve("missing.properties");

        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(configFile)
        );
    }

    @Test
    void shouldRejectOrderLimitGreaterThanAvailableTickets()
            throws IOException {

        Path configFile = createConfig(
                "app.environment=dev\n"
                        + "ticket.available.count=5\n"
                        + "ticket.order.max=10\n"
                        + "ticket.cancellation.enabled=true\n"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(configFile)
        );
    }

    private Path createConfig(String content) throws IOException {
        Path configFile = tempDir.resolve("application.properties");
        Files.writeString(configFile, content);
        return configFile;
    }
}