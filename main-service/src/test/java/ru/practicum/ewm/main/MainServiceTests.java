package ru.practicum.ewm.main;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.ewm.main.category.controller.AdminCategoryController;
import ru.practicum.ewm.main.category.controller.PublicCategoryController;
import ru.practicum.ewm.main.category.dto.CategoryDto;
import ru.practicum.ewm.main.category.dto.NewCategoryDto;
import ru.practicum.ewm.main.category.service.CategoryService;
import ru.practicum.ewm.main.exception.ConflictException;
import ru.practicum.ewm.main.exception.NotFoundException;
import ru.practicum.ewm.main.user.controller.AdminUserController;
import ru.practicum.ewm.main.user.dto.NewUserRequest;
import ru.practicum.ewm.main.user.dto.UserDto;
import ru.practicum.ewm.main.user.service.UserService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AdminUserController.class,
        AdminCategoryController.class,
        PublicCategoryController.class
})
class MainServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @MockBean
    private CategoryService categoryService;

    @Test
    void registerUserShouldReturn201() throws Exception {
        NewUserRequest request = new NewUserRequest("ivan@mail.ru", "Иван");
        UserDto response = new UserDto(1L, "Иван", "ivan@mail.ru");

        when(userService.createUser(any())).thenReturn(response);

        mockMvc.perform(post("/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.email").value("ivan@mail.ru"));
    }

    @Test
    void registerDuplicateUserShouldReturn409Conflict() throws Exception {
        NewUserRequest request = new NewUserRequest("ivan@mail.ru", "Иван");

        when(userService.createUser(any())).thenThrow(new ConflictException("Email already exists"));

        mockMvc.perform(post("/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value("CONFLICT"));
    }

    @Test
    void addCategoryShouldReturn201() throws Exception {
        NewCategoryDto request = new NewCategoryDto("Концерты");
        CategoryDto response = new CategoryDto(1L, "Концерты");

        when(categoryService.addCategory(any())).thenReturn(response);

        mockMvc.perform(post("/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Концерты"));
    }

    @Test
    void getMissingCategoryShouldReturn404NotFound() throws Exception {
        when(categoryService.getCategory(99L)).thenThrow(new NotFoundException("Category with id=99 was not found"));

        mockMvc.perform(get("/categories/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value("NOT_FOUND"));
    }
}