package ru.practicum.shareit.item;

import ru.practicum.shareit.item.model.Item;

import java.util.List;

public interface ItemService {
    Item create(Long ownerId, Item item);

    Item update(Long ownerId, Long itemId, Item item);

    Item getById(Long itemId);

    List<Item> getAllByOwner(Long ownerId);

    List<Item> search(String text);
}
