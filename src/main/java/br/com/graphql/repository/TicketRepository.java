package br.com.graphql.repository;

import br.com.graphql.domain.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    int countByBooking_EventId(Long eventId);
    boolean existsByBooking_EventIdAndSeatNo(Long eventId, Integer seatNo);
    List<Ticket> findByBooking_Id(Long bookingId);
}
