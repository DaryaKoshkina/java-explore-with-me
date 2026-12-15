package ru.practicum.ewm.stats.server.mapper;

import lombok.experimental.UtilityClass;
import ru.practicum.ewm.stats.dto.EndpointHit;
import ru.practicum.ewm.stats.server.model.Hit;

@UtilityClass
public class StatsMapper {

    public static Hit toHit(EndpointHit dto) {
        return Hit.builder()
                .id(dto.getId())
                .app(dto.getApp())
                .uri(dto.getUri())
                .ip(dto.getIp())
                .created(dto.getTimestamp())
                .build();
    }

    public static EndpointHit toEndpointHit(Hit entity) {
        return EndpointHit.builder()
                .id(entity.getId())
                .app(entity.getApp())
                .uri(entity.getUri())
                .ip(entity.getIp())
                .timestamp(entity.getCreated())
                .build();
    }
}