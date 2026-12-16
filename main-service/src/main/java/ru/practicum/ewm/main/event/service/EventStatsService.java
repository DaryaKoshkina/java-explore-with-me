package ru.practicum.ewm.main.event.service;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.practicum.ewm.main.event.model.Event;
import ru.practicum.ewm.stats.client.StatsClient;
import ru.practicum.ewm.stats.dto.EndpointHit;
import ru.practicum.ewm.stats.dto.ViewStats;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventStatsService {

    private final StatsClient statsClient;

    public void sendHit(HttpServletRequest request) {
        try {
            statsClient.hit(EndpointHit.builder()
                    .app("ewm-main-service")
                    .uri(request.getRequestURI())
                    .ip(request.getRemoteAddr())
                    .timestamp(LocalDateTime.now())
                    .build());
        } catch (Exception e) {
            log.warn("Не удалось отправить статистику: {}", e.getMessage());
        }
    }

    public Map<Long, Long> getViewsMap(List<Event> events) {
        if (events.isEmpty()) {
            return Map.of();
        }
        List<String> uris = events.stream()
                .map(e -> "/events/" + e.getId())
                .toList();
        LocalDateTime start = events.stream()
                .map(Event::getCreatedOn)
                .min(LocalDateTime::compareTo)
                .orElse(LocalDateTime.now().minusYears(1));

        Map<Long, Long> viewsMap = new HashMap<>();
        try {
            List<ViewStats> stats = statsClient.getStats(start, LocalDateTime.now().plusMinutes(1), uris, true);
            for (ViewStats stat : stats) {
                String uri = stat.getUri();
                Long eventId = Long.parseLong(uri.substring("/events/".length()));
                viewsMap.put(eventId, stat.getHits());
            }
        } catch (Exception e) {
            log.warn("Не удалось получить статистику просмотров: {}", e.getMessage());
        }
        return viewsMap;
    }
}