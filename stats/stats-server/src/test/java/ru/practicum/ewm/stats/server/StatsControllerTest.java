package ru.practicum.ewm.stats.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.ewm.stats.dto.EndpointHit;
import ru.practicum.ewm.stats.dto.ViewStats;
import ru.practicum.ewm.stats.server.controller.StatsController;
import ru.practicum.ewm.stats.server.exception.ValidationException;
import ru.practicum.ewm.stats.server.service.StatsService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StatsController.class)
class StatsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private StatsService statsService;

    @Test
    void hitShouldReturn201Created() throws Exception {
        EndpointHit inputDto = EndpointHit.builder()
                .app("ewm-main-service")
                .uri("/events/1")
                .ip("192.163.0.1")
                .timestamp(LocalDateTime.of(2022, 9, 6, 11, 0, 23))
                .build();

        EndpointHit savedDto = EndpointHit.builder()
                .id(1L)
                .app("ewm-main-service")
                .uri("/events/1")
                .ip("192.163.0.1")
                .timestamp(LocalDateTime.of(2022, 9, 6, 11, 0, 23))
                .build();

        when(statsService.saveHit(any(EndpointHit.class))).thenReturn(savedDto);

        mockMvc.perform(post("/hit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inputDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.app").value("ewm-main-service"))
                .andExpect(jsonPath("$.uri").value("/events/1"));
    }

    @Test
    void hitWithBlankAppShouldReturn400() throws Exception {
        EndpointHit invalidDto = EndpointHit.builder()
                .app("")
                .uri("/events/1")
                .ip("192.163.0.1")
                .timestamp(LocalDateTime.of(2022, 9, 6, 11, 0, 23))
                .build();

        mockMvc.perform(post("/hit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getStatsShouldReturn200Ok() throws Exception {
        ViewStats viewStats = ViewStats.builder()
                .app("ewm-main-service")
                .uri("/events/1")
                .hits(5L)
                .build();

        when(statsService.getStats(any(), any(), any(), anyBoolean()))
                .thenReturn(List.of(viewStats));

        mockMvc.perform(get("/stats")
                        .param("start", "2022-09-06 10:00:00")
                        .param("end", "2022-09-06 12:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].app").value("ewm-main-service"))
                .andExpect(jsonPath("$[0].hits").value(5));
    }

    @Test
    void getStatsWithInvalidDatesShouldReturn400() throws Exception {
        when(statsService.getStats(any(), any(), any(), anyBoolean()))
                .thenThrow(new ValidationException("Invalid dates"));

        mockMvc.perform(get("/stats")
                        .param("start", "2022-09-06 12:00:00")
                        .param("end", "2022-09-06 10:00:00"))
                .andExpect(status().isBadRequest());
    }
}