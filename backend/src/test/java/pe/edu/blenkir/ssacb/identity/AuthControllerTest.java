package pe.edu.blenkir.ssacb.identity;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class AuthControllerTest {
    private final AuthenticationManager auth = mock(AuthenticationManager.class);
    private final UserAccountRepository users = mock(UserAccountRepository.class);
    private final StudentRepository students = mock(StudentRepository.class);
    private final JwtService jwt = mock(JwtService.class);
    private final AuthController controller = new AuthController(auth, users, students, jwt);

    @Test
    void inactiveStudentCannotLoginAndReceivesInactiveMessage() {
        var user = UserAccount.builder().username("student-demo").role(Role.ESTUDIANTE)
                .activo(true).build();
        when(users.findByUsername("student-demo")).thenReturn(Optional.of(user));
        when(students.findByUser_Username("student-demo"))
                .thenReturn(Optional.of(Student.builder().activo(false).build()));

        var response = controller.login(new AuthController.LoginRequest("student-demo", "secret"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("Tu usuario está inactivo.",
                ((java.util.Map<?, ?>) Objects.requireNonNull(response.getBody())).get("message"));
        verifyNoInteractions(auth, jwt);
    }

    @Test
    void inactiveUserAccountCannotLogin() {
        var user = UserAccount.builder().username("student-demo").role(Role.ESTUDIANTE)
                .activo(false).build();
        when(users.findByUsername("student-demo")).thenReturn(Optional.of(user));

        var response = controller.login(new AuthController.LoginRequest("student-demo", "secret"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verifyNoInteractions(auth, jwt, students);
    }

    @Test
    void activeStudentStillReceivesSessionAfterSuccessfulAuthentication() {
        var user = UserAccount.builder().username("student-demo").displayName("Estudiante Demo")
                .role(Role.ESTUDIANTE).activo(true).build();
        when(users.findByUsername("student-demo")).thenReturn(Optional.of(user));
        when(students.findByUser_Username("student-demo"))
                .thenReturn(Optional.of(Student.builder().activo(true).build()));
        when(jwt.generate(user)).thenReturn("signed-token");

        var response = controller.login(new AuthController.LoginRequest("student-demo", "secret"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        var body = (AuthController.AuthResponse) Objects.requireNonNull(response.getBody());
        assertEquals("signed-token", body.token());
        assertEquals("ESTUDIANTE", body.role());
        verify(auth).authenticate(any());
    }
}
