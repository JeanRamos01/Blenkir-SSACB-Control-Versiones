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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Objects;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserAccountAdminControllerTest {
    private final UserAccountRepository users = mock(UserAccountRepository.class);
    private final StudentRepository students = mock(StudentRepository.class);
    private final TeacherRepository teachers = mock(TeacherRepository.class);
    private final GuardianRepository guardians = mock(GuardianRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final AuditService audit = mock(AuditService.class);
    private final UserAccountAdminController controller =
            new UserAccountAdminController(users, students, teachers, guardians, encoder, audit);

    @Test
    void resetsUsingTheConfiguredEncoderAndDoesNotReturnPassword() {
        UserAccount user = UserAccount.builder().id(7L).username("student-demo")
                .displayName("Estudiante DEMO").role(Role.ESTUDIANTE).activo(true)
                .passwordHash("old-hash").build();
        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(encoder.encode("NewSecurePassword123!")).thenReturn("bcrypt-hash");
        when(users.save(Objects.requireNonNull(user))).thenReturn(user);
        when(students.findByUser_Username("student-demo")).thenReturn(Optional.empty());
        when(teachers.findByUser_Username("student-demo")).thenReturn(Optional.empty());
        when(guardians.findByUser_Username("student-demo")).thenReturn(Optional.empty());
        var auth = new UsernamePasswordAuthenticationToken("admin", null);

        var result = controller.resetPassword(7L,
                new UserAccountAdminController.PasswordReset("NewSecurePassword123!"), auth);

        assertEquals("bcrypt-hash", user.getPasswordHash());
        assertEquals("student-demo", result.username());
        assertFalse(result.toString().contains("NewSecurePassword123!"));
        verify(audit).logChange("admin","RESTABLECER_PASSWORD","USUARIO",7L,null,
                java.util.Map.of("credencialActualizada",true),null,"admin");
    }

    @Test
    void endpointIsRestrictedToAdministrators() {
        var authorization = UserAccountAdminController.class.getAnnotation(PreAuthorize.class);
        assertNotNull(authorization);
        assertEquals("hasRole('ADMINISTRADOR')", authorization.value());
    }
}
