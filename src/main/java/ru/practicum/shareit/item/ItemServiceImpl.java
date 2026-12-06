package ru.practicum.shareit.item;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.UserRepository;

@Service
public class ItemServiceImpl implements ItemService {
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public ItemServiceImpl(ItemRepository itemRepository, UserRepository userRepository) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    @Override
    public Item create(Long ownerId, Item item) {
        validate(item);
        item.setOwner(userRepository.findById(ownerId).orElseThrow(() -> new NotFoundException("Owner not found")));
        return itemRepository.save(item);
    }

    @Override
    public Item update(Long ownerId, Long itemId, Item item) {
        Item existing = getById(itemId);
        if (!userRepository.existsById(ownerId)) {
            throw new NotFoundException("User not found");
        }

        if (existing.getOwner() == null || !Objects.equals(existing.getOwner().getId(), ownerId)) {
            throw new ForbiddenException("Only owner can update item");
        }
        if (item.getName() != null) {
            if (item.getName().isBlank()) throw new ValidationException("Name cannot be blank");
            existing.setName(item.getName());
        }
        if (item.getDescription() != null) {
            if (item.getDescription().isBlank()) throw new ValidationException("Description cannot be blank");
            existing.setDescription(item.getDescription());
        }
        if (item.getAvailable() != null) {
            existing.setAvailable(item.getAvailable());
        }
        return itemRepository.save(existing);
    }

    @Override
    public Item getById(Long itemId) {
        return itemRepository.findById(itemId).orElseThrow(() -> new NotFoundException("Item not found"));
    }

    @Override
    public List<Item> getAllByOwner(Long ownerId) {
        return itemRepository.findByOwnerId(ownerId);
    }

    @Override
    public List<Item> search(String text) {
        return itemRepository.search(text);
    }

    private void validate(Item item) {
        if (item == null || item.getName() == null || item.getName().isBlank() || item.getDescription() == null || item.getDescription().isBlank() || item.getAvailable() == null) {
            throw new ValidationException("Invalid item");
        }
    }
}
