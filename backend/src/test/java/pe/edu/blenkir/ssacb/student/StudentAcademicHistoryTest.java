package pe.edu.blenkir.ssacb.student;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import pe.edu.blenkir.ssacb.common.*;
import pe.edu.blenkir.ssacb.course.*;
import pe.edu.blenkir.ssacb.enrollment.*;
import pe.edu.blenkir.ssacb.guardian.*;
import pe.edu.blenkir.ssacb.identity.*;
import pe.edu.blenkir.ssacb.staff.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SuppressWarnings("null")
class StudentAcademicHistoryTest {
    private final StudentRepository students=mock(StudentRepository.class);
    private final UserAccountRepository users=mock(UserAccountRepository.class);
    private final PasswordEncoder encoder=mock(PasswordEncoder.class);
    private final DniUniquenessService dni=mock(DniUniquenessService.class);
    private final TeacherRepository teachers=mock(TeacherRepository.class);
    private final CourseRepository courses=mock(CourseRepository.class);
    private final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    private final GuardianStudentRepository guardianStudents=mock(GuardianStudentRepository.class);
    private final AuditService audit=mock(AuditService.class);
    private final StudentController controller=new StudentController(students,users,encoder,dni,teachers,
            courses,enrollments,guardianStudents,audit);

    @Test
    void teacherHistoryIsLimitedToAssignedCoursesAndOmitsGuardianContacts(){
        var student=Student.builder().id(5L).build();
        var teacher=Teacher.builder().id(7L).activo(true).build();
        var assignedCourse=Course.builder().id(20L).nombre("Comunicación").grado("5").seccion("A").build();
        var unrelatedCourse=Course.builder().id(30L).nombre("Matemática").grado("4").seccion("B").build();
        when(students.findById(5L)).thenReturn(Optional.of(student));
        when(teachers.findByUser_Username("docente")).thenReturn(Optional.of(teacher));
        when(courses.findByTeacher_IdAndActivoTrue(7L)).thenReturn(List.of(assignedCourse));
        when(enrollments.findByStudent_IdAndActivoTrue(5L)).thenReturn(List.of(
                Enrollment.builder().student(student).course(assignedCourse).activo(true).build()));
        when(enrollments.findByStudent_IdOrderByIdDesc(5L)).thenReturn(List.of(
                Enrollment.builder().student(student).course(assignedCourse).activo(false).build(),
                Enrollment.builder().student(student).course(unrelatedCourse).activo(false).build()));
        var auth=new UsernamePasswordAuthenticationToken("docente","",
                List.of(new SimpleGrantedAuthority("ROLE_DOCENTE")));

        var history=controller.academicHistory(5L,auth);

        assertEquals(1,history.enrollments().size());
        assertEquals(20L,history.enrollments().get(0).courseId());
        assertTrue(history.guardians().isEmpty());
        verify(guardianStudents,never()).findByStudent_IdAndAutorizadoTrue(5L);
    }

    @Test
    void teacherCannotOpenHistoryForStudentOutsideAssignedRoster(){
        var student=Student.builder().id(5L).build();
        var teacher=Teacher.builder().id(7L).activo(true).build();
        var assignedCourse=Course.builder().id(20L).build();
        var otherCourse=Course.builder().id(30L).build();
        when(students.findById(5L)).thenReturn(Optional.of(student));
        when(teachers.findByUser_Username("docente")).thenReturn(Optional.of(teacher));
        when(courses.findByTeacher_IdAndActivoTrue(7L)).thenReturn(List.of(assignedCourse));
        when(enrollments.findByStudent_IdAndActivoTrue(5L)).thenReturn(List.of(
                Enrollment.builder().student(student).course(otherCourse).activo(true).build()));
        var auth=new UsernamePasswordAuthenticationToken("docente","",
                List.of(new SimpleGrantedAuthority("ROLE_DOCENTE")));

        assertThrows(AccessDeniedException.class,()->controller.academicHistory(5L,auth));
        verify(enrollments,never()).findByStudent_IdOrderByIdDesc(5L);
    }
}
