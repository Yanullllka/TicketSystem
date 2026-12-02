package tickets;

import org.junit.jupiter.api.Test;
import tickets.model.Customer;
import tickets.model.Event;
import tickets.model.Ticket;
import tickets.repository.InMemoryTicketRepository;
import tickets.repository.TicketRepository;
import tickets.service.TicketService;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

class TicketServiceTest {

    @Test
    void shouldBuyTicketSuccessfully() {

        TicketRepository repository = new InMemoryTicketRepository();
        TicketService service = new TicketService(repository);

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

        service.buyTicket(1, event, customer);

        assertEquals(99, event.getAvailableSeats());
        assertNotNull(service.findTicket(1));
    }

    @Test
    void shouldNotBuyTicketWhenNoSeatsAvailable() {

        TicketRepository repository = new InMemoryTicketRepository();
        TicketService service = new TicketService(repository);

        Event event = new Event(
                1,
                "Small Concert",
                "Club",
                1
        );

        Customer customer = new Customer(
                1,
                "Anna",
                "anna@example.com"
        );

        service.buyTicket(1, event, customer);

        assertThrows(
                IllegalStateException.class,
                () -> service.buyTicket(2, event, customer)
        );
    }

    @Test
    void shouldReturnSeatAfterTicketCancellation() {

        TicketRepository repository = new InMemoryTicketRepository();

        TicketService service = new TicketService(
                repository,
                null,
                "test-secret"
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

        service.buyTicket(1, event, customer);

        assertEquals(99, event.getAvailableSeats());

        service.cancelTicket(1, "test-secret");

        assertEquals(100, event.getAvailableSeats());
        assertNull(service.findTicket(1));
    }

    @Test
    void shouldRejectCancellationWithIncorrectSecret() {

        TicketRepository repository = new InMemoryTicketRepository();

        TicketService service = new TicketService(
                repository,
                null,
                "test-secret"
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

        service.buyTicket(1, event, customer);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.cancelTicket(1, "wrong-secret")
        );

        assertNotNull(service.findTicket(1));
        assertEquals(99, event.getAvailableSeats());
    }

    @Test
    void shouldRejectCancellationWhenSecretIsNotConfigured() {

        TicketRepository repository = new InMemoryTicketRepository();
        TicketService service = new TicketService(repository);

        assertThrows(
                IllegalStateException.class,
                () -> service.cancelTicket(1, "test-secret")
        );
    }

    @Test
    void shouldBuyLastAvailableSeatSuccessfully() {

        TicketRepository repository = new InMemoryTicketRepository();
        TicketService service = new TicketService(repository);

        Event event = new Event(
                3,
                "Final Concert",
                "Minsk Arena",
                1
        );

        Customer customer = new Customer(
                2,
                "Maria",
                "maria@example.com"
        );

        service.buyTicket(10, event, customer);

        assertEquals(0, event.getAvailableSeats());
        assertNotNull(service.findTicket(10));
    }

    @Test
    void shouldLogErrorWhenRepositorySaveFails() {

        TicketRepository failingRepository = new TicketRepository() {

            @Override
            public void save(Ticket ticket) {
                throw new RuntimeException("Ошибка сохранения билета");
            }

            @Override
            public Ticket findById(int id) {
                return null;
            }

            @Override
            public void delete(int id) {
            }

            @Override
            public List<Ticket> findAll() {
                return new ArrayList<>();
            }
        };

        TicketService service = new TicketService(failingRepository);

        Event event = new Event(
                1,
                "Концерт",
                "Минск",
                10
        );

        Customer customer = new Customer(
                1,
                "Иван",
                "ivan@example.com"
        );

        assertThrows(
                RuntimeException.class,
                () -> service.buyTicket(1, event, customer)
        );
    }
}