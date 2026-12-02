package tickets.service;

import io.micrometer.core.instrument.Timer;
import monitoring.MetricsConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tickets.config.ApplicationConfig;
import tickets.model.Customer;
import tickets.model.Event;
import tickets.model.Ticket;
import tickets.repository.TicketRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

public class TicketService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(TicketService.class);

    private final TicketRepository repository;
    private final ApplicationConfig config;
    private final String cancellationSecret;

    public TicketService(TicketRepository repository) {
        this(repository, null, null);
    }

    public TicketService(
            TicketRepository repository,
            ApplicationConfig config) {
        this(repository, config, null);
    }

    public TicketService(
            TicketRepository repository,
            ApplicationConfig config,
            String cancellationSecret) {

        this.repository = repository;
        this.config = config;
        this.cancellationSecret = cancellationSecret;
    }

    /**
     * Покупает один билет.
     */
    public Ticket buyTicket(
            int ticketId,
            Event event,
            Customer customer
    ) {

        LOGGER.info("Запрошена покупка билета. ID билета: {}", ticketId);

        MetricsConfig.getTotalOperations().increment();

        Timer.Sample sample = Timer.start(MetricsConfig.getRegistry());

        try {

            if (event.getAvailableSeats() <= 0) {
                LOGGER.warn(
                        "Покупка билета отклонена: нет свободных мест. ID билета: {}",
                        ticketId
                );

                MetricsConfig.getErrorPurchases().increment();

                throw new IllegalStateException(
                        "Невозможно купить билет: свободных мест нет"
                );
            }

            try {
                event.reserveSeat();

                Ticket ticket = new Ticket(
                        ticketId,
                        event,
                        customer
                );

                repository.save(ticket);

                LOGGER.info(
                        "Билет успешно куплен. ID билета: {}",
                        ticketId
                );

                MetricsConfig.getSuccessfulPurchases().increment();

                return ticket;

            } catch (RuntimeException exception) {

                MetricsConfig.getErrorPurchases().increment();

                LOGGER.error(
                        "Ошибка при покупке билета. ID билета: {}",
                        ticketId,
                        exception
                );

                throw exception;
            }

        } finally {
            sample.stop(MetricsConfig.getPurchaseDuration());
        }
    }

    /**
     * Оформляет заказ на несколько билетов.
     */
    public List<Ticket> buyTickets(
            int firstTicketId,
            Event event,
            Customer customer,
            int quantity
    ) {

        LOGGER.info(
                "Запрошен заказ билетов. Количество: {}",
                quantity
        );

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Количество билетов должно быть больше нуля."
            );
        }

        if (config != null
                && quantity > config.getMaxTicketsPerOrder()) {

            LOGGER.warn(
                    "Заказ отклонён: превышен лимит билетов. Запрошено: {}, лимит: {}",
                    quantity,
                    config.getMaxTicketsPerOrder()
            );

            throw new IllegalArgumentException(
                    "Превышен лимит билетов в одном заказе. Максимум: "
                            + config.getMaxTicketsPerOrder()
            );
        }

        if (quantity > event.getAvailableSeats()) {

            LOGGER.warn(
                    "Заказ отклонён: недостаточно свободных мест. Запрошено: {}, доступно: {}",
                    quantity,
                    event.getAvailableSeats()
            );

            throw new IllegalStateException(
                    "Недостаточно свободных мест. Доступно: "
                            + event.getAvailableSeats()
            );
        }

        List<Ticket> purchasedTickets = new ArrayList<>();

        for (int i = 0; i < quantity; i++) {
            Ticket ticket = buyTicket(
                    firstTicketId + i,
                    event,
                    customer
            );

            purchasedTickets.add(ticket);
        }

        LOGGER.info(
                "Заказ успешно оформлен. Количество билетов: {}",
                purchasedTickets.size()
        );

        return purchasedTickets;
    }

    /**
     * Отменяет покупку билета после проверки секретного ключа.
     */
    public void cancelTicket(int ticketId, String providedSecret) {

        if (config != null && !config.isCancellationEnabled()) {
            LOGGER.warn("Отмена билетов запрещена конфигурацией.");

            throw new IllegalStateException(
                    "Отмена заказов отключена."
            );
        }

        if (cancellationSecret == null || cancellationSecret.isBlank()) {
            LOGGER.warn("Отмена билета отклонена: секретный ключ не настроен.");

            throw new IllegalStateException(
                    "Секретный ключ отмены не настроен."
            );
        }

        if (providedSecret == null
                || !MessageDigest.isEqual(
                cancellationSecret.getBytes(StandardCharsets.UTF_8),
                providedSecret.getBytes(StandardCharsets.UTF_8)
        )) {

            LOGGER.warn(
                    "Отмена билета отклонена: неверный секретный ключ. ID: {}",
                    ticketId
            );

            throw new IllegalArgumentException(
                    "Неверный секретный ключ отмены."
            );
        }

        Ticket ticket = repository.findById(ticketId);

        if (ticket == null) {
            LOGGER.warn(
                    "Не удалось отменить билет: билет не найден. ID: {}",
                    ticketId
            );

            throw new IllegalArgumentException(
                    "Билет не найден"
            );
        }

        Event event = ticket.getEvent();

        repository.delete(ticketId);

        event.releaseSeat();

        LOGGER.info(
                "Билет успешно отменён. ID билета: {}",
                ticketId
        );
    }

    public Ticket findTicket(int ticketId) {
        return repository.findById(ticketId);
    }
}