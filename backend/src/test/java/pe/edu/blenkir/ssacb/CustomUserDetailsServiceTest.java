package pe.edu.blenkir.ssacb;

import org.junit.jupiter.api.Test;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

class CustomUserDetailsServiceTest {
    private final UserAccountRepository users = mock(UserAccountRepository.class);
    private final StudentRepository students = mock(StudentRepository.class);
    private final CustomUserDetailsService service = new CustomUserDetailsService(users, students);

    @Test
    void inactiveStudentAccountIsDisabledForLoginAndExistingTokens() {
        when(users.findByUsername("student-demo")).thenReturn(Optional.of(UserAccount.builder()
                .username("student-demo").passwordHash("hash").role(Role.ESTUDIANTE).activo(true).build()));
        when(students.findByUser_Username("student-demo"))
                .thenReturn(Optional.of(Student.builder().activo(false).build()));

        var details = service.loadUserByUsername("student-demo");

        assertFalse(details.isEnabled());
    }
}
