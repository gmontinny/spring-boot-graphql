package br.com.graphql.service;

import br.com.graphql.domain.Artist;
import br.com.graphql.domain.Event;
import br.com.graphql.domain.Venue;
import br.com.graphql.dto.EventInput;
import br.com.graphql.repository.EventRepository;
import br.com.graphql.repository.VenueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EventService {
    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final ArtistService artistService;

    public EventService(EventRepository eventRepository, VenueRepository venueRepository, ArtistService artistService) {
        this.eventRepository = eventRepository;
        this.venueRepository = venueRepository;
        this.artistService = artistService;
    }

    public List<Event> list() {
        return eventRepository.findAll();
    }

    public Event get(Long id) {
        return eventRepository.findById(id).orElse(null);
    }

    @Transactional
    public Event create(EventInput input) {
        Venue venue = venueRepository.findById(input.venueId().longValue())
                .orElseThrow(() -> new IllegalArgumentException("Venue não encontrado: " + input.venueId()));

        List<Artist> artists = artistService.findAllByIds(input.artistIds());
        if (artists.size() != input.artistIds().size()) {
            throw new IllegalArgumentException("Um ou mais artistas não encontrados");
        }

        Event e = Event.builder()
                .name(input.name())
                .description(input.description())
                .eventDate(input.eventDate())
                .category(input.category())
                .imageUrl(input.imageUrl())
                .venueId(venue.getId())
                .artists(artists)
                .build();
        return eventRepository.save(e);
    }
}
