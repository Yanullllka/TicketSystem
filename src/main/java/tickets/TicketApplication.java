package tickets;

import tickets.model.Customer;
import tickets.model.Event;
import tickets.repository.InMemoryTicketRepository;
import tickets.repository.TicketRepository;
import tickets.service.TicketService;

import java.util.Scanner;

public class TicketApplication {

    public static void main(String[] args) {

        TicketRepository repository =
                new InMemoryTicketRepository();

        // Получаем секретный ключ из переменной окружения
        String cancellationSecret =
                System.getenv("CANCELLATION_SECRET");

        TicketService service =
                new TicketService(
                        repository,
                        null,
                        cancellationSecret
                );

        Event event = new Event(
                1,
                "Rock Festival",
                "Minsk Arena",
                100
        );

        Customer customer = new Customer(
                1,
                "Anna",
                "anna@example.com"
        );

        System.out.println("Мероприятие: " + event.getName());

        System.out.println(
                "Свободных мест: " +
                        event.getAvailableSeats()
        );

        service.buyTicket(
                1,
                event,
                customer
        );

        System.out.println(
                "После покупки: " +
                        event.getAvailableSeats()
        );

        Scanner scanner = new Scanner(System.in);

        System.out.print("Введите секретный ключ для отмены билета: ");

        String providedSecret = scanner.nextLine();

        try {
            service.cancelTicket(1, providedSecret);

            System.out.println(
                    "После отмены: " +
                            event.getAvailableSeats()
            );

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            System.out.println(
                    "Отмена отклонена: " +
                            exception.getMessage()
            );
        }
    }
}