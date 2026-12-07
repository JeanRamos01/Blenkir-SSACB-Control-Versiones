package pe.edu.blenkir.ssacb.security;
import pe.edu.blenkir.ssacb.config.*;
import pe.edu.blenkir.ssacb.security.*;
import pe.edu.blenkir.ssacb.common.*;
import pe.edu.blenkir.ssacb.identity.*;
import pe.edu.blenkir.ssacb.student.*;
import pe.edu.blenkir.ssacb.guardian.*;
import pe.edu.blenkir.ssacb.staff.*;
import pe.edu.blenkir.ssacb.academic.*;
import pe.edu.blenkir.ssacb.year.*;
import pe.edu.blenkir.ssacb.period.*;
import pe.edu.blenkir.ssacb.course.*;
import pe.edu.blenkir.ssacb.enrollment.*;
import pe.edu.blenkir.ssacb.evaluation.*;
import pe.edu.blenkir.ssacb.grade.*;
import pe.edu.blenkir.ssacb.competency.*;
import pe.edu.blenkir.ssacb.attendance.*;
import pe.edu.blenkir.ssacb.schedule.*;
import pe.edu.blenkir.ssacb.calendar.*;
import pe.edu.blenkir.ssacb.finance.*;
import pe.edu.blenkir.ssacb.communication.*;
import pe.edu.blenkir.ssacb.reporting.*;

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
