package br.com.graphql.service;

import br.com.graphql.domain.User;
import br.com.graphql.dto.UserInput;
import br.com.graphql.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User create(UserInput input) {
        userRepository.findByEmail(input.email()).ifPresent(u -> {
            throw new IllegalArgumentException("Email já cadastrado");
        });
        User user = User.builder()
                .name(input.name())
                .email(input.email())
                .build();
        return userRepository.save(user);
    }
}
