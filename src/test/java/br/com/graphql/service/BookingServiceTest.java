package br.com.graphql.service;

import br.com.graphql.domain.Booking;
import br.com.graphql.domain.Event;
import br.com.graphql.domain.User;
import br.com.graphql.domain.Venue;
import br.com.graphql.dto.BookingInput;
import br.com.graphql.repository.EventRepository;
import br.com.graphql.repository.TicketRepository;
import br.com.graphql.repository.UserRepository;
import br.com.graphql.repository.VenueRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class BookingServiceTest {

    @Autowired
    private BookingService bookingService;
    @Autowired
    private VenueRepository venueRepository;
    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private TicketRepository ticketRepository;

    private User user;
    private Venue venue;
    private Event event;

    @BeforeEach
    void setUp() {
        ticketRepository.deleteAll();
        eventRepository.deleteAll();
        venueRepository.deleteAll();
        userRepository.deleteAll();

        user = userRepository.save(User.builder().name("Tester").email("tester@example.com").build());
        venue = venueRepository.save(Venue.builder()
                .name("Test Venue")
                .address("Addr")
                .location("São Paulo")
                .capacity(100)
                .build());
        event = eventRepository.save(Event.builder()
                .name("E1")
                .description("D1")
                .eventDate("2026-01-01T12:00:00Z")
                .category("MUSIC")
                .venueId(venue.getId())
                .build());
    }

    @Test
    void deveRejeitarAssentosDuplicadosNoInput() {
        BookingInput input = new BookingInput(event.getId().intValue(), List.of(10, 10, 11), user.getId().intValue());
        assertThatThrownBy(() -> bookingService.create(input))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("duplicados");
    }

    @Test
    void deveRejeitarAssentoJaReservado() {
        // Reserva inicial com assento 10
        BookingInput first = new BookingInput(event.getId().intValue(), List.of(10), user.getId().intValue());
        bookingService.create(first);

        // Nova reserva tentando o mesmo assento
        BookingInput second = new BookingInput(event.getId().intValue(), List.of(10), user.getId().intValue());
        assertThatThrownBy(() -> bookingService.create(second))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("já reservado");
    }

    @Test
    void deveRejeitarCapacidadeExcedida() {
        // Ajusta capacidade menor para facilitar teste de excedente
        venue.setCapacity(3);
        venueRepository.save(venue);

        // Já vende 2 assentos
        bookingService.create(new BookingInput(event.getId().intValue(), List.of(1, 2), user.getId().intValue()));

        // Tenta vender mais 2 -> total 4 > capacidade 3
        BookingInput over = new BookingInput(event.getId().intValue(), List.of(3, 4), user.getId().intValue());
        assertThatThrownBy(() -> bookingService.create(over))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Assento fora da capacidade do local");
    }

    @Test
    void deveCriarReservaValidaComPrecoCorreto() {
        BookingInput input = new BookingInput(event.getId().intValue(), List.of(1, 2, 3), user.getId().intValue());
        Booking booking = bookingService.create(input);

        assertThat(booking.getId()).isNotNull();
        assertThat(booking.getTickets()).hasSize(3);
        assertThat(booking.getPrice()).isEqualByComparingTo(new BigDecimal("300.00"));
        assertThat(booking.getBookingDate()).isNotBlank();
    }
}
