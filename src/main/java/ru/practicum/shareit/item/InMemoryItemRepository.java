package ru.practicum.shareit.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.Locale;

import org.springframework.stereotype.Repository;
import ru.practicum.shareit.item.model.Item;

@Repository
public class InMemoryItemRepository implements ItemRepository {
    private final ConcurrentHashMap<Long, Item> items = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0L);

    @Override
    public Item save(Item item) {
        if (item.getId() == null) {
            item.setId(sequence.incrementAndGet());
        }
        items.put(item.getId(), item);
        return item;
    }

    @Override
    public Optional<Item> findById(Long id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public List<Item> findByOwnerId(Long ownerId) {
        return items.values().stream().filter(i -> i.getOwner() != null && ownerId.equals(i.getOwner().getId()))
                .sorted(Comparator.comparing(Item::getId)).collect(Collectors.toList());
    }

    @Override
    public List<Item> search(String text) {
        if (text == null || text.isBlank()) {
            return new ArrayList<>();
        }
        String needle = text.toLowerCase(Locale.ROOT);
        return items.values().stream()
                .filter(i -> Boolean.TRUE.equals(i.getAvailable()))
                .filter(i -> containsIgnoreCase(i.getName(), needle) || containsIgnoreCase(i.getDescription(), needle))
                .sorted(Comparator.comparing(Item::getId))
                .collect(Collectors.toList());
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    @Override
    public void deleteById(Long id) {
        items.remove(id);
    }
}
