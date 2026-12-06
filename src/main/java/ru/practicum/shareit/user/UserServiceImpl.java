package ru.practicum.shareit.user;

import java.util.List;

import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository repository;

    public UserServiceImpl(UserRepository repository) {
        this.repository = repository;
    }

    @Override
    public User create(User user) {
        validate(user);
        repository.findByEmail(user.getEmail()).ifPresent(u -> {
            throw new ConflictException("Email already exists");
        });
        return repository.save(user);
    }

    @Override
    public User update(Long userId, User user) {
        User existing = getById(userId);
        if (user.getName() != null) {
            if (user.getName().isBlank()) {
                throw new ValidationException("User name cannot be blank");
            }
            existing.setName(user.getName());
        }
        if (user.getEmail() != null) {
            if (user.getEmail().isBlank() || !user.getEmail().contains("@")) {
                throw new ValidationException("Invalid email");
            }
            if (!existing.getEmail().equals(user.getEmail()) && repository.findByEmail(user.getEmail()).isPresent()) {
                throw new ConflictException("Email already exists");
            }
            existing.setEmail(user.getEmail());
        }
        return repository.save(existing);
    }

    @Override
    public User getById(Long userId) {
        return repository.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Override
    public List<User> getAll() {
        return repository.findAll();
    }

    @Override
    public void delete(Long userId) {
        getById(userId);
        repository.deleteById(userId);
    }

    private void validate(User user) {
        if (user == null || user.getName() == null || user.getName().isBlank() || user.getEmail() == null || user.getEmail().isBlank()) {
            throw new ValidationException("User name and email must be provided");
        }
    }
}
