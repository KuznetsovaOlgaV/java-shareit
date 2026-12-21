package ru.practicum.shareit.item;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.UserRepository;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.model.Comment;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingMapper;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.dto.BookingShortDto;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;


@Service
@Transactional(readOnly = true)
public class ItemServiceImpl implements ItemService {
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CommentRepository commentRepository;

    public ItemServiceImpl(ItemRepository itemRepository,
                           UserRepository userRepository,
                           BookingRepository bookingRepository,
                           CommentRepository commentRepository) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.commentRepository = commentRepository;
    }

    @Override
    @Transactional
    public Item create(Long ownerId, Item item) {
        validate(item);
        item.setId(null);
        item.setOwner(userRepository.findById(ownerId).orElseThrow(() -> new NotFoundException("Owner not found")));
        return itemRepository.save(item);
    }

    @Override
    @Transactional
    public Item update(Long ownerId, Long itemId, Item item) {
        Item existing = itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Item not found"));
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
    public ItemDetailsDto getById(Long userId, Long itemId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Item not found"));
        List<CommentDto> comments = commentRepository.findByItemIdOrderByCreatedDesc(itemId)
                .stream()
                .map(CommentMapper::toCommentDto)
                .toList();

        BookingShortDto lastBooking = null;
        BookingShortDto nextBooking = null;
        if (userId != null && Objects.equals(item.getOwner().getId(), userId)) {
            LocalDateTime now = LocalDateTime.now();
            List<Booking> bookings = bookingRepository.findByItemIdAndStatusOrderByStartAsc(
                    itemId, BookingStatus.APPROVED);
            lastBooking = findLastBooking(bookings, now);
            nextBooking = findNextBooking(bookings, now);
        }
        return ItemMapper.toItemDetailsDto(item, lastBooking, nextBooking, comments);
    }

    @Override
    public List<ItemDetailsDto> getAllByOwner(Long ownerId) {
        if (!userRepository.existsById(ownerId)) {
            throw new NotFoundException("User not found");
        }
        List<Item> items = itemRepository.findByOwnerIdOrderByIdAsc(ownerId);
        List<Long> itemIds = items.stream().map(Item::getId).toList();
        if (itemIds.isEmpty()) {
            return List.of();
        }

        Map<Long, List<CommentDto>> commentsByItem = commentRepository
                .findByItemIdInOrderByCreatedDesc(itemIds)
                .stream()
                .collect(Collectors.groupingBy(
                        c -> c.getItem().getId(),
                        Collectors.mapping(CommentMapper::toCommentDto, Collectors.toList())));

        Map<Long, List<Booking>> bookingsByItem = bookingRepository
                .findByItemIdInAndStatusOrderByStartAsc(itemIds, BookingStatus.APPROVED)
                .stream()
                .collect(Collectors.groupingBy(b -> b.getItem().getId()));

        LocalDateTime now = LocalDateTime.now();
        return items.stream()
                .map(item -> {
                    List<Booking> itemBookings = bookingsByItem.getOrDefault(item.getId(), List.of());
                    return ItemMapper.toItemDetailsDto(
                            item,
                            findLastBooking(itemBookings, now),
                            findNextBooking(itemBookings, now),
                            commentsByItem.getOrDefault(item.getId(), List.of()));
                })
                .toList();
    }

    @Override
    public List<Item> search(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return itemRepository.search(text);
    }

    private void validate(Item item) {
        if (item == null || item.getName() == null || item.getName().isBlank() || item.getDescription() == null || item.getDescription().isBlank() || item.getAvailable() == null) {
            throw new ValidationException("Invalid item");
        }
    }

    @Override
    @Transactional
    public CommentDto addComment(Long userId, Long itemId, CommentDto dto) {
        if (dto == null || dto.getText() == null || dto.getText().isBlank()) {
            throw new ValidationException("Comment text must not be blank");
        }
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Item not found"));

        boolean hasCompletedBooking = bookingRepository.existsByItemIdAndBookerIdAndStatusAndEndIsLessThanEqual(
                itemId, userId, BookingStatus.APPROVED, LocalDateTime.now());
        if (!hasCompletedBooking) {
            throw new ValidationException("User has no completed booking for this item");
        }

        Comment comment = CommentMapper.toComment(dto, item, author, LocalDateTime.now());
        return CommentMapper.toCommentDto(commentRepository.save(comment));
    }

    private BookingShortDto findLastBooking(List<Booking> bookings, LocalDateTime now) {
        return bookings.stream()
                .filter(b -> !b.getStart().isAfter(now))
                .max(Comparator.comparing(Booking::getStart))
                .map(BookingMapper::toBookingShortDto)
                .orElse(null);
    }

    private BookingShortDto findNextBooking(List<Booking> bookings, LocalDateTime now) {
        return bookings.stream()
                .filter(b -> b.getStart().isAfter(now))
                .min(Comparator.comparing(Booking::getStart))
                .map(BookingMapper::toBookingShortDto)
                .orElse(null);
    }
}
