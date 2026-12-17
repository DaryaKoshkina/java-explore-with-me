package ru.practicum.ewm.main;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.ewm.main.comment.dto.CommentDto;
import ru.practicum.ewm.main.comment.dto.NewCommentDto;
import ru.practicum.ewm.main.comment.model.Comment;
import ru.practicum.ewm.main.comment.repository.CommentRepository;
import ru.practicum.ewm.main.comment.service.CommentServiceImpl;
import ru.practicum.ewm.main.event.model.Event;
import ru.practicum.ewm.main.event.model.EventState;
import ru.practicum.ewm.main.event.repository.EventRepository;
import ru.practicum.ewm.main.exception.ConflictException;
import ru.practicum.ewm.main.user.model.User;
import ru.practicum.ewm.main.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EventRepository eventRepository;

    @InjectMocks
    private CommentServiceImpl commentService;

    @Test
    void addCommentShouldSaveWhenEventIsPublished() {
        User author = User.builder().id(1L).name("Иван").email("ivan@mail.ru").build();
        Event event = Event.builder().id(10L).state(EventState.PUBLISHED).build();
        NewCommentDto dto = new NewCommentDto("Отличное мероприятие!");

        Comment saved = Comment.builder()
                .id(100L)
                .text("Отличное мероприятие!")
                .event(event)
                .author(author)
                .created(LocalDateTime.now())
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        when(commentRepository.save(any(Comment.class))).thenReturn(saved);

        CommentDto result = commentService.addComment(1L, 10L, dto);

        assertEquals(100L, result.getId());
        assertEquals("Отличное мероприятие!", result.getText());
    }

    @Test
    void addCommentShouldThrowConflictWhenEventNotPublished() {
        User author = User.builder().id(1L).name("Иван").email("ivan@mail.ru").build();
        Event event = Event.builder().id(10L).state(EventState.PENDING).build();
        NewCommentDto dto = new NewCommentDto("Текст");

        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));

        assertThrows(ConflictException.class, () -> commentService.addComment(1L, 10L, dto));
    }

    @Test
    void updateCommentShouldThrowConflictWhenUserIsNotAuthor() {
        User author = User.builder().id(1L).name("Иван").build();
        Comment existing = Comment.builder().id(100L).author(author).text("Старый текст").build();

        when(userRepository.existsById(2L)).thenReturn(true);
        when(commentRepository.findById(100L)).thenReturn(Optional.of(existing));

        assertThrows(ConflictException.class,
                () -> commentService.updateComment(2L, 100L, new NewCommentDto("Новый текст")));
    }
}