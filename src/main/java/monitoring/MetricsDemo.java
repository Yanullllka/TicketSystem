package monitoring;

import java.util.List;
import java.util.Scanner;

import tickets.config.ApplicationConfig;
import tickets.model.Customer;
import tickets.model.Event;
import tickets.model.Ticket;
import tickets.repository.InMemoryTicketRepository;
import tickets.repository.TicketRepository;
import tickets.service.TicketService;

public class MetricsDemo {

    public static void main(String[] args) throws Exception {

        // Загружаем конфигурацию приложения
        ApplicationConfig config = ApplicationConfig.load();

        // Выводим используемое окружение
        System.out.println("==================================");
        System.out.println("       TICKET SYSTEM");
        System.out.println("==================================");
        System.out.println("Окружение: " + config.getEnvironment());
        System.out.println(
                "Доступно билетов: " + config.getAvailableTickets()
        );
        System.out.println(
                "Максимум билетов в заказе: "
                        + config.getMaxTicketsPerOrder()
        );
        System.out.println(
                "Отмена заказов: "
                        + (config.isCancellationEnabled()
                        ? "разрешена" : "запрещена")
        );

        // Запускаем HTTP-сервер метрик
        MetricsServer.startServer();

        // Создаём репозиторий
        TicketRepository repository = new InMemoryTicketRepository();

        // Создаём сервис с загруженной конфигурацией
        String cancellationSecret = System.getenv("CANCELLATION_SECRET");

        TicketService ticketService = new TicketService(
                repository,
                config,
                cancellationSecret
        );

        // Создаём мероприятие с количеством мест из конфигурации
        Event availableEvent = new Event(
                1,
                "Концерт",
                "Минск",
                config.getAvailableTickets()
        );

        // Создаём мероприятие для проверки отказа при отсутствии мест
        Event soldOutEvent = new Event(
                2,
                "Фестиваль",
                "Минск",
                1
        );

        // Создаём покупателя
        Customer customer = new Customer(
                1,
                "Иван Иванов",
                "ivan@example.com"
        );

        int ticketId = 1001;

        // Заранее продаём единственное место на фестиваль
        ticketService.buyTicket(
                ticketId++,
                soldOutEvent,
                customer
        );

        Scanner scanner = new Scanner(System.in);

        while (true) {

            System.out.println();
            System.out.println("========== МЕНЮ ==========");
            System.out.println("1 — Купить билеты");
            System.out.println("2 — Купить билет на распроданное мероприятие");
            System.out.println("3 — Показать текущие метрики");
            System.out.println("4 — Отменить билет");
            System.out.println("0 — Завершить работу");
            System.out.print("Ваш выбор: ");

            String choice = scanner.nextLine();

            switch (choice) {

                case "1":
                    try {
                        System.out.print(
                                "Введите количество билетов: "
                        );

                        int quantity = Integer.parseInt(
                                scanner.nextLine()
                        );

                        List<Ticket> tickets = ticketService.buyTickets(
                                ticketId,
                                availableEvent,
                                customer,
                                quantity
                        );

                        ticketId += tickets.size();

                        System.out.println(
                                "Заказ успешно оформлен!"
                        );
                        System.out.println(
                                "Куплено билетов: " + tickets.size()
                        );
                        System.out.println(
                                "Осталось мест: "
                                        + availableEvent.getAvailableSeats()
                        );

                    } catch (NumberFormatException exception) {
                        System.out.println(
                                "Ошибка: необходимо ввести целое число."
                        );

                    } catch (IllegalArgumentException
                             | IllegalStateException exception) {

                        System.out.println(
                                "Покупка отклонена: "
                                        + exception.getMessage()
                        );
                    }
                    break;

                case "2":
                    try {
                        ticketService.buyTicket(
                                ticketId++,
                                soldOutEvent,
                                customer
                        );

                    } catch (IllegalStateException exception) {
                        System.out.println(
                                "Покупка отклонена: "
                                        + exception.getMessage()
                        );
                    }
                    break;

                case "3":
                    System.out.println(
                            MetricsConfig.getRegistry().scrape()
                    );
                    break;

                case "4":
                    try {
                        System.out.print("Введите ID билета для отмены: ");

                        int cancelId = Integer.parseInt(scanner.nextLine());

                        System.out.print("Введите секретный ключ отмены: ");

                        String providedSecret = scanner.nextLine();

                        ticketService.cancelTicket(cancelId, providedSecret);

                        System.out.println("Билет успешно отменён.");

                    } catch (NumberFormatException exception) {
                        System.out.println("Ошибка: ID должен быть целым числом.");

                    } catch (IllegalArgumentException
                             | IllegalStateException exception) {

                        System.out.println(
                                "Отмена отклонена: " + exception.getMessage()
                        );
                    }
                    break;

                case "0":
                    System.out.println(
                            "Работа программы завершена."
                    );
                    return;

                default:
                    System.out.println(
                            "Неверный выбор. Попробуйте ещё раз."
                    );
            }
        }
    }
}