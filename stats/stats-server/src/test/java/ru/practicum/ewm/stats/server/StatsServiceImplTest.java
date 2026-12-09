package ru.practicum.ewm.stats.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.ewm.stats.dto.EndpointHit;
import ru.practicum.ewm.stats.dto.ViewStats;
import ru.practicum.ewm.stats.server.exception.ValidationException;
import ru.practicum.ewm.stats.server.model.Hit;
import ru.practicum.ewm.stats.server.repository.StatsRepository;
import ru.practicum.ewm.stats.server.service.StatsServiceImpl;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatsServiceImplTest {

    @Mock
    private StatsRepository statsRepository;

    @InjectMocks
    private StatsServiceImpl statsService;

    @Test
    void saveHitShouldSaveAndReturnDto() {
        LocalDateTime now = LocalDateTime.of(2022, 9, 6, 11, 0, 23);
        EndpointHit input = EndpointHit.builder()
                .app("ewm-main-service")
                .uri("/events/1")
                .ip("192.163.0.1")
                .timestamp(now)
                .build();

        Hit saved = Hit.builder()
                .id(1L)
                .app("ewm-main-service")
                .uri("/events/1")
                .ip("192.163.0.1")
                .created(now)
                .build();

        when(statsRepository.save(any(Hit.class))).thenReturn(saved);

        EndpointHit result = statsService.saveHit(input);

        assertEquals(1L, result.getId());
        assertEquals("ewm-main-service", result.getApp());
        verify(statsRepository).save(any(Hit.class));
    }

    @Test
    void getStatsShouldThrowValidationExceptionWhenStartAfterEnd() {
        assertThrows(ValidationException.class, () ->
                statsService.getStats("2022-09-06 12:00:00", "2022-09-06 10:00:00", null, false)
        );
    }

    @Test
    void getStatsShouldCallUniqueRepositoryMethodWhenUniqueIsTrue() {
        ViewStats stat = new ViewStats("ewm-main-service", "/events/1", 2L);
        when(statsRepository.findUniqueStats(any(), any())).thenReturn(List.of(stat));

        List<ViewStats> result = statsService.getStats(
                "2022-09-06 10:00:00",
                "2022-09-06 12:00:00",
                null,
                true
        );

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).getHits());
        verify(statsRepository).findUniqueStats(any(), any());
    }

    @Test
    void getStatsShouldCallUrisRepositoryMethodWhenUrisProvided() {
        ViewStats stat = new ViewStats("ewm-main-service", "/events/1", 4L);
        List<String> uris = List.of("/events/1");
        when(statsRepository.findAllStatsByUris(any(), any(), any())).thenReturn(List.of(stat));

        List<ViewStats> result = statsService.getStats(
                "2022-09-06 10:00:00",
                "2022-09-06 12:00:00",
                uris,
                false
        );

        assertEquals(1, result.size());
        verify(statsRepository).findAllStatsByUris(any(), any(), any());
    }
}