package pe.edu.blenkir.ssacb.guardian;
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
import pe.edu.blenkir.ssacb.institutional.SchoolInstitutionConfigRepository;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SuppressWarnings("null")
class GuardianLinkTest {
    private final GuardianRepository guardians=mock(GuardianRepository.class);
    private final GuardianStudentRepository links=mock(GuardianStudentRepository.class);
    private final StudentRepository students=mock(StudentRepository.class);
    private final UserAccountRepository users=mock(UserAccountRepository.class);
    private final PasswordEncoder encoder=mock(PasswordEncoder.class);
    private final GradeRepository grades=mock(GradeRepository.class);
    private final AttendanceRepository attendances=mock(AttendanceRepository.class);
    private final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    private final DniUniquenessService dni=mock(DniUniquenessService.class);
    private final AcademicRiskService risk=mock(AcademicRiskService.class);
    private final AuditService audit=mock(AuditService.class);
    private final SchoolInstitutionConfigRepository institutionConfigs=mock(SchoolInstitutionConfigRepository.class);
    private final GuardianController controller=new GuardianController(
            guardians,links,students,users,encoder,grades,attendances,enrollments,dni,risk,audit,institutionConfigs);

    @Test
    void reactivatesExistingUnauthorizedLinkInsteadOfDuplicatingIt(){
        var guardian=Guardian.builder().id(1L).nombres("Ana").apellidos("Rojas").build();
        var student=Student.builder().id(2L).codigo("EST001").dni("12345678")
                .nombres("Lucía").apellidos("Rojas").build();
        var link=GuardianStudent.builder().id(9L).guardian(guardian).student(student)
                .parentesco("Madre").autorizado(false).build();
        when(guardians.findById(1L)).thenReturn(Optional.of(guardian));
        when(students.findById(2L)).thenReturn(Optional.of(student));
        when(links.findByGuardian_IdAndStudent_IdAndAutorizadoTrue(1L,2L)).thenReturn(Optional.empty());
        when(links.findByGuardian_IdAndStudent_Id(1L,2L)).thenReturn(Optional.of(link));
        when(links.save(link)).thenReturn(link);

        var result=controller.link(1L,2L,"Representante");

        assertTrue(link.isAutorizado());
        assertEquals("Representante",link.getParentesco());
        assertEquals(2L,result.id());
        verify(links,times(1)).save(link);
    }

    @Test
    void revokesExistingLinkWithoutDeletingRecord(){
        var link=GuardianStudent.builder().id(9L).autorizado(true).build();
        when(links.findByGuardian_IdAndStudent_Id(1L,2L)).thenReturn(Optional.of(link));

        controller.revokeLink(1L,2L);

        assertFalse(link.isAutorizado());
        verify(links).save(link);
        verify(links,never()).delete(any(GuardianStudent.class));
    }
}
