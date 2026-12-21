package ru.practicum.shareit.item;

import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.model.Item;

import java.util.List;

public interface ItemService {
    Item create(Long ownerId, Item item);

    Item update(Long ownerId, Long itemId, Item item);

    ItemDetailsDto getById(Long userId, Long itemId);

    List<ItemDetailsDto> getAllByOwner(Long ownerId);

    List<Item> search(String text);

    CommentDto addComment(Long userId, Long itemId, CommentDto dto);
}
