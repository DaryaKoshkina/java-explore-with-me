package ru.practicum.ewm.stats.server.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.stats.dto.EndpointHit;
import ru.practicum.ewm.stats.dto.ViewStats;
import ru.practicum.ewm.stats.server.exception.ValidationException;
import ru.practicum.ewm.stats.server.mapper.StatsMapper;
import ru.practicum.ewm.stats.server.model.Hit;
import ru.practicum.ewm.stats.server.repository.StatsRepository;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatsServiceImpl implements StatsService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final StatsRepository statsRepository;

    @Override
    @Transactional
    public EndpointHit saveHit(EndpointHit hitDto) {
        log.info("Сохранение информации о запросе: app={}, uri={}, ip={}",
                hitDto.getApp(), hitDto.getUri(), hitDto.getIp());
        Hit savedHit = statsRepository.save(StatsMapper.toHit(hitDto));
        return StatsMapper.toEndpointHit(savedHit);
    }

    @Override
    public List<ViewStats> getStats(String start, String end, List<String> uris, boolean unique) {
        LocalDateTime startTime = parseDateTime(start);
        LocalDateTime endTime = parseDateTime(end);

        if (startTime.isAfter(endTime)) {
            throw new ValidationException("Дата начала диапазона не может быть позже даты окончания.");
        }

        boolean hasUris = uris != null && !uris.isEmpty();

        if (unique) {
            return hasUris
                    ? statsRepository.findUniqueStatsByUris(startTime, endTime, uris)
                    : statsRepository.findUniqueStats(startTime, endTime);
        } else {
            return hasUris
                    ? statsRepository.findAllStatsByUris(startTime, endTime, uris)
                    : statsRepository.findAllStats(startTime, endTime);
        }
    }

    private LocalDateTime parseDateTime(String dateTimeStr) {
        String decoded = URLDecoder.decode(dateTimeStr, StandardCharsets.UTF_8);
        return LocalDateTime.parse(decoded, FORMATTER);
    }
}