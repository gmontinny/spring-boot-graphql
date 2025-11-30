package br.com.graphql.service;

import br.com.graphql.domain.Artist;
import br.com.graphql.repository.ArtistRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ArtistService {
    private final ArtistRepository artistRepository;

    public ArtistService(ArtistRepository artistRepository) {
        this.artistRepository = artistRepository;
    }

    public List<Artist> findAllByIds(List<Integer> ids) {
        List<Long> longIds = ids.stream().map(Integer::longValue).collect(Collectors.toList());
        return artistRepository.findAllById(longIds);
    }
}
