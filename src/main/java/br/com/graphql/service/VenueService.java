package br.com.graphql.service;

import br.com.graphql.domain.Venue;
import br.com.graphql.dto.VenueInput;
import br.com.graphql.repository.VenueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VenueService {
    private final VenueRepository venueRepository;

    public VenueService(VenueRepository venueRepository) {
        this.venueRepository = venueRepository;
    }

    @Transactional
    public Venue create(VenueInput input) {
        Venue v = Venue.builder()
                .name(input.name())
                .address(input.address())
                .location(input.location())
                .capacity(input.capacity())
                .build();
        return venueRepository.save(v);
    }

    public List<Venue> list() {
        return venueRepository.findAll();
    }

    public Venue get(Long id) {
        return venueRepository.findById(id).orElse(null);
    }
}
