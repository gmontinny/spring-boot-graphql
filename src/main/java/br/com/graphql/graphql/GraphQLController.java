package br.com.graphql.graphql;

import br.com.graphql.domain.*;
import br.com.graphql.dto.*;
import br.com.graphql.service.*;
import br.com.graphql.view.WeatherView;
import org.springframework.graphql.data.method.annotation.*;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Controller
public class GraphQLController {

    private final UserService userService;
    private final VenueService venueService;
    private final EventService eventService;
    private final BookingService bookingService;
    private final WeatherService weatherService;

    public GraphQLController(UserService userService,
                             VenueService venueService,
                             EventService eventService,
                             BookingService bookingService,
                             WeatherService weatherService) {
        this.userService = userService;
        this.venueService = venueService;
        this.eventService = eventService;
        this.bookingService = bookingService;
        this.weatherService = weatherService;
    }

    // Queries
    @QueryMapping
    @Transactional(readOnly = true)
    public List<Event> events() {
        return eventService.list();
    }

    @QueryMapping
    @Transactional(readOnly = true)
    public Event event(@Argument Long id) {
        return eventService.get(id);
    }

    @QueryMapping
    @Transactional(readOnly = true)
    public List<Venue> venues() {
        return venueService.list();
    }

    @QueryMapping
    @Transactional(readOnly = true)
    public Venue venue(@Argument Long id) {
        return venueService.get(id);
    }

    @QueryMapping
    @Transactional(readOnly = true)
    public List<Booking> bookings(@Argument Integer eventId) {
        return bookingService.listByEvent(eventId.longValue());
    }

    // Mutations
    @MutationMapping
    public User createUser(@Argument UserInput userInput) {
        return userService.create(userInput);
    }

    @MutationMapping
    public Venue createVenue(@Argument VenueInput venueInput) {
        return venueService.create(venueInput);
    }

    @MutationMapping
    public Event createEvent(@Argument EventInput eventInput) {
        return eventService.create(eventInput);
    }

    @MutationMapping
    public Booking createBooking(@Argument BookingInput bookingInput) {
        return bookingService.create(bookingInput);
    }

    // Schema mappings for nested fields
    @SchemaMapping(typeName = "Event", field = "venue")
    @Transactional(readOnly = true)
    public Venue venue(Event event) {
        return event.getVenue();
    }

    @SchemaMapping(typeName = "Event", field = "artists")
    @Transactional(readOnly = true)
    public List<Artist> artists(Event event) {
        return event.getArtists();
    }

    @SchemaMapping(typeName = "Venue", field = "events")
    @Transactional(readOnly = true)
    public List<Event> events(Venue venue) {
        // Lazy reverse mapping handled via repository if needed; simple getter may suffice if loaded
        return venue.getEvents();
    }

    @SchemaMapping(typeName = "Venue", field = "weather")
    public WeatherView weather(Venue venue) {
        return weatherService.getWeatherForLocation(venue.getLocation());
    }

    @QueryMapping
    public WeatherView weatherByCoordinates(@Argument Double lat, @Argument Double lon) {
        if (lat == null || lon == null) {
            throw new IllegalArgumentException("Parâmetros lat e lon são obrigatórios");
        }
        return weatherService.getWeatherByCoordinates(lat, lon);
    }

    @SchemaMapping(typeName = "Booking", field = "tickets")
    @Transactional(readOnly = true)
    public List<Ticket> tickets(Booking booking) {
        return booking.getTickets();
    }

    @SchemaMapping(typeName = "Ticket", field = "booking")
    @Transactional(readOnly = true)
    public Booking booking(Ticket ticket) {
        return ticket.getBooking();
    }
}
