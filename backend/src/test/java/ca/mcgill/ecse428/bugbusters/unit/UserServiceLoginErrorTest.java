package ca.mcgill.ecse428.bugbusters.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ca.mcgill.ecse428.bugbusters.model.User;
import ca.mcgill.ecse428.bugbusters.repository.UserRepository;
import ca.mcgill.ecse428.bugbusters.service.UserIdGenerator;
import ca.mcgill.ecse428.bugbusters.service.UserService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// TID016 - login error cases and error messages (repository is mocked)
@ExtendWith(MockitoExtension.class)
class UserServiceLoginErrorTest {

    @Mock
    private UserRepository repository;

    @Mock
    private UserIdGenerator idGenerator; // not used by login, but needed by the constructor

    private UserService service;

    private final User john = new User("0001", "John Doe", "john.doe@gmail.com", "Quack123#");

    @BeforeEach
    void setUp() {
        service = new UserService(repository, idGenerator);
    }

    private String loginError(String email, String password) {
        return assertThrows(IllegalArgumentException.class, () -> service.login(email, password)).getMessage();
    }

    // ---- Wrong credentials: same message for both, so accounts can't be guessed ----

    @ParameterizedTest
    @ValueSource(strings = {"Wrong123#", "quack123#", "QUACK123#", "Quack123", "Quack123# "})
    void wrongPasswordIsRejected(String wrongPassword) {
        when(repository.findByEmailIgnoreCase("john.doe@gmail.com")).thenReturn(Optional.of(john));
        assertEquals("Invalid email or password", loginError("john.doe@gmail.com", wrongPassword));
    }

    @Test
    void unregisteredEmailIsRejected() {
        when(repository.findByEmailIgnoreCase("jane.doe@gmail.com")).thenReturn(Optional.empty());
        assertEquals("Invalid email or password", loginError("jane.doe@gmail.com", "Quack123#"));
    }

    @Test
    void unknownEmailAndWrongPasswordGiveTheSameMessage() {
        when(repository.findByEmailIgnoreCase("john.doe@gmail.com")).thenReturn(Optional.of(john));
        when(repository.findByEmailIgnoreCase("jane.doe@gmail.com")).thenReturn(Optional.empty());
        assertEquals(loginError("jane.doe@gmail.com", "Quack123#"), loginError("john.doe@gmail.com", "Wrong123#"));
    }

    @Test
    void invalidCredentialsMessageMatchesTheConstant() {
        when(repository.findByEmailIgnoreCase("jane.doe@gmail.com")).thenReturn(Optional.empty());
        assertEquals(UserService.INVALID_CREDENTIALS, loginError("jane.doe@gmail.com", "Quack123#"));
    }

    // ---- Blank or malformed input: rejected before the database is queried ----

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void blankEmailIsRejected(String email) {
        assertEquals("Email is required", loginError(email, "Quack123#"));
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @ValueSource(strings = {"john.doe.gmail.com", "john.doe@", "@gmail.com", "john doe@gmail.com", "john..doe@gmail.com"})
    void malformedEmailIsRejected(String email) {
        assertEquals("Invalid email format", loginError(email, "Quack123#"));
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void blankPasswordIsRejected(String password) {
        assertEquals(UserService.PASSWORD_REQUIRED, loginError("john.doe@gmail.com", password));
        verifyNoInteractions(repository);
    }

    @Test
    void emailIsCheckedBeforePassword() {
        assertEquals("Email is required", loginError("", ""));
    }

    @Test
    void wrongPasswordStillLooksUpTheNormalizedEmail() {
        when(repository.findByEmailIgnoreCase("john.doe@gmail.com")).thenReturn(Optional.of(john));
        loginError("  John.Doe@Gmail.com ", "Wrong123#");
        verify(repository).findByEmailIgnoreCase("john.doe@gmail.com");
    }
}
