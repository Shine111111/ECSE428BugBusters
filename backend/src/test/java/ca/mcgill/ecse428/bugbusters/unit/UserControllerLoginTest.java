package ca.mcgill.ecse428.bugbusters.unit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ca.mcgill.ecse428.bugbusters.controller.UserController;
import ca.mcgill.ecse428.bugbusters.model.User;
import ca.mcgill.ecse428.bugbusters.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// TID021 - unit tests for the login endpoint POST /users/login (the service is mocked)
@WebMvcTest(UserController.class)
class UserControllerLoginTest {

    private static final String JOHN_DOE_LOGIN = "{\"email\":\"john.doe@gmail.com\",\"password\":\"Quack123#\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    private final User john = new User("0001", "John Doe", "john.doe@gmail.com", "Quack123#");

    private ResultActions postLogin(String json) throws Exception {
        return mockMvc.perform(post("/users/login").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // ---- Successful login ----

    @Test
    void validCredentialsReturn200WithTheUser() throws Exception {
        when(userService.login("john.doe@gmail.com", "Quack123#")).thenReturn(john);

        postLogin(JOHN_DOE_LOGIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("0001"))
                .andExpect(jsonPath("$.name").value("John Doe"))
                .andExpect(jsonPath("$.email").value("john.doe@gmail.com"));
    }

    @Test
    void responseNeverContainsThePassword() throws Exception {
        when(userService.login("john.doe@gmail.com", "Quack123#")).thenReturn(john);

        postLogin(JOHN_DOE_LOGIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void passesTheSubmittedEmailAndPasswordToTheService() throws Exception {
        when(userService.login(any(), any())).thenReturn(john);

        postLogin("{\"email\":\"John.Doe@Gmail.com\",\"password\":\"Quack123#\"}")
                .andExpect(status().isOk());
        // the service normalizes the email, so the controller passes it unchanged
        verify(userService).login("John.Doe@Gmail.com", "Quack123#");
    }

    // ---- Wrong credentials: 401 ----

    @Test
    void wrongPasswordOrUnknownEmailReturns401() throws Exception {
        when(userService.login(any(), any()))
                .thenThrow(new IllegalArgumentException(UserService.INVALID_CREDENTIALS));

        postLogin(JOHN_DOE_LOGIN)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid email or password"))
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    // ---- Invalid input: 400 ----

    @ParameterizedTest
    @ValueSource(strings = {"Email is required", "Invalid email format", UserService.PASSWORD_REQUIRED})
    void invalidInputReturns400WithTheMessage(String message) throws Exception {
        when(userService.login(any(), any())).thenThrow(new IllegalArgumentException(message));

        postLogin(JOHN_DOE_LOGIN)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(message))
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    @Test
    void missingFieldsArePassedToTheServiceAsNull() throws Exception {
        when(userService.login(null, null))
                .thenThrow(new IllegalArgumentException("Email is required"));

        postLogin("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Email is required"));
    }

    @Test
    void malformedJsonReturns400WithoutCallingTheService() throws Exception {
        postLogin("{not json")
                .andExpect(status().isBadRequest());
        verifyNoInteractions(userService);
    }

    @Test
    void missingBodyReturns400WithoutCallingTheService() throws Exception {
        mockMvc.perform(post("/users/login").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(userService);
    }

    @Test
    void getIsNotAllowed() throws Exception {
        mockMvc.perform(get("/users/login"))
                .andExpect(status().isMethodNotAllowed());
    }
}
