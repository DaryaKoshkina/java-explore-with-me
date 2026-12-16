package ru.practicum.ewm.main.compilation.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.main.compilation.dto.CompilationDto;
import ru.practicum.ewm.main.compilation.dto.NewCompilationDto;
import ru.practicum.ewm.main.compilation.dto.UpdateCompilationRequest;
import ru.practicum.ewm.main.compilation.mapper.CompilationMapper;
import ru.practicum.ewm.main.compilation.model.Compilation;
import ru.practicum.ewm.main.compilation.repository.CompilationRepository;
import ru.practicum.ewm.main.event.dto.EventShortDto;
import ru.practicum.ewm.main.event.mapper.EventMapper;
import ru.practicum.ewm.main.event.model.Event;
import ru.practicum.ewm.main.event.repository.EventRepository;
import ru.practicum.ewm.main.event.service.EventStatsService;
import ru.practicum.ewm.main.exception.NotFoundException;
import ru.practicum.ewm.main.request.model.RequestStatus;
import ru.practicum.ewm.main.request.repository.RequestRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CompilationServiceImpl implements CompilationService {

    private final CompilationRepository compilationRepository;
    private final EventRepository eventRepository;
    private final RequestRepository requestRepository;
    private final EventStatsService eventStatsService;

    @Override
    @Transactional
    public CompilationDto saveCompilation(NewCompilationDto dto) {
        Set<Event> events = (dto.getEvents() == null || dto.getEvents().isEmpty())
                ? Collections.emptySet()
                : new HashSet<>(eventRepository.findByIdIn(new ArrayList<>(dto.getEvents())));

        Compilation compilation = CompilationMapper.toCompilation(dto, events);
        Compilation saved = compilationRepository.save(compilation);
        return toDtoWithEventStats(saved);
    }

    @Override
    @Transactional
    public void deleteCompilation(Long compId) {
        if (!compilationRepository.existsById(compId)) {
            throw new NotFoundException("Compilation with id=" + compId + " was not found");
        }
        compilationRepository.deleteById(compId);
    }

    @Override
    @Transactional
    public CompilationDto updateCompilation(Long compId, UpdateCompilationRequest request) {
        Compilation compilation = compilationRepository.findById(compId)
                .orElseThrow(() -> new NotFoundException("Compilation with id=" + compId + " was not found"));

        if (request.getEvents() != null) {
            Set<Event> events = request.getEvents().isEmpty()
                    ? Collections.emptySet()
                    : new HashSet<>(eventRepository.findByIdIn(new ArrayList<>(request.getEvents())));
            compilation.setEvents(events);
        }
        if (request.getPinned() != null) {
            compilation.setPinned(request.getPinned());
        }
        if (request.getTitle() != null) {
            compilation.setTitle(request.getTitle());
        }

        Compilation updated = compilationRepository.save(compilation);
        return toDtoWithEventStats(updated);
    }

    @Override
    public List<CompilationDto> getCompilations(Boolean pinned, int from, int size) {
        Pageable pageable = PageRequest.of(from / size, size, Sort.by("id").ascending());
        List<Compilation> compilations = (pinned == null)
                ? compilationRepository.findAll(pageable).getContent()
                : compilationRepository.findByPinned(pinned, pageable).getContent();

        return compilations.stream()
                .map(this::toDtoWithEventStats)
                .toList();
    }

    @Override
    public CompilationDto getCompilationById(Long compId) {
        Compilation compilation = compilationRepository.findById(compId)
                .orElseThrow(() -> new NotFoundException("Compilation with id=" + compId + " was not found"));
        return toDtoWithEventStats(compilation);
    }

    private CompilationDto toDtoWithEventStats(Compilation compilation) {
        if (compilation.getEvents() == null || compilation.getEvents().isEmpty()) {
            return CompilationMapper.toCompilationDto(compilation, Collections.emptyList());
        }

        List<Event> events = new ArrayList<>(compilation.getEvents());
        List<Long> eventIds = events.stream().map(Event::getId).toList();

        Map<Long, Long> confirmedMap = new HashMap<>();
        for (Object[] row : requestRepository.countConfirmedRequestsByEventIds(eventIds, RequestStatus.CONFIRMED)) {
            confirmedMap.put((Long) row[0], (Long) row[1]);
        }

        Map<Long, Long> viewsMap = eventStatsService.getViewsMap(events);

        List<EventShortDto> eventDtos = events.stream()
                .map(e -> EventMapper.toEventShortDto(
                        e,
                        confirmedMap.getOrDefault(e.getId(), 0L),
                        viewsMap.getOrDefault(e.getId(), 0L)))
                .toList();

        return CompilationMapper.toCompilationDto(compilation, eventDtos);
    }
}