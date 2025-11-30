package br.com.graphql.service;

import br.com.graphql.domain.Booking;
import br.com.graphql.domain.Event;
import br.com.graphql.domain.Ticket;
import br.com.graphql.dto.BookingInput;
import br.com.graphql.repository.BookingRepository;
import br.com.graphql.repository.EventRepository;
import br.com.graphql.repository.TicketRepository;
import br.com.graphql.repository.VenueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class BookingService {
    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;

    public BookingService(BookingRepository bookingRepository,
                          TicketRepository ticketRepository,
                          EventRepository eventRepository,
                          VenueRepository venueRepository) {
        this.bookingRepository = bookingRepository;
        this.ticketRepository = ticketRepository;
        this.eventRepository = eventRepository;
        this.venueRepository = venueRepository;
    }

    public List<Booking> listByEvent(Long eventId) {
        return bookingRepository.findByEventId(eventId);
    }

    @Transactional
    public Booking create(BookingInput input) {
        Event event = eventRepository.findById(input.eventId().longValue())
                .orElseThrow(() -> new IllegalArgumentException("Evento não encontrado: " + input.eventId()));

        var venue = venueRepository.findById(event.getVenueId())
                .orElseThrow(() -> new IllegalStateException("Venue do evento não encontrado"));

        // Validate seats
        if (input.seats().isEmpty()) {
            throw new IllegalArgumentException("Nenhum assento solicitado");
        }
        Set<Integer> uniqueSeats = new HashSet<>(input.seats());
        if (uniqueSeats.size() != input.seats().size()) {
            throw new IllegalArgumentException("Assentos duplicados no pedido");
        }

        for (Integer seat : uniqueSeats) {
            if (seat < 1 || seat > venue.getCapacity()) {
                throw new IllegalArgumentException("Assento fora da capacidade do local: " + seat);
            }
            if (ticketRepository.existsByBooking_EventIdAndSeatNo(event.getId(), seat)) {
                throw new IllegalArgumentException("Assento já reservado: " + seat);
            }
        }

        int alreadySold = ticketRepository.countByBooking_EventId(event.getId());
        if (alreadySold + uniqueSeats.size() > venue.getCapacity()) {
            throw new IllegalArgumentException("Capacidade excedida para o venue");
        }

        // Simple pricing rule: 100.00 per seat
        BigDecimal price = BigDecimal.valueOf(100.00 * uniqueSeats.size());

        Booking booking = Booking.builder()
                .bookingDate(OffsetDateTime.now().toString())
                .eventId(event.getId())
                .userId(input.userId().longValue())
                .price(price)
                .build();

        List<Ticket> tickets = new ArrayList<>();
        for (Integer seat : uniqueSeats) {
            Ticket t = Ticket.builder()
                    .seatNo(seat)
                    .booking(booking)
                    .build();
            tickets.add(t);
        }
        booking.setTickets(tickets);

        return bookingRepository.save(booking);
    }
}
