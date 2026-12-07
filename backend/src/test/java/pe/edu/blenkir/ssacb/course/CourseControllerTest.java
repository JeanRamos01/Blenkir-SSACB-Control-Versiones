package pe.edu.blenkir.ssacb.course;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@SuppressWarnings("null")
class CourseControllerTest {
    private final CourseRepository courses = mock(CourseRepository.class);
    private final TeacherRepository teachers = mock(TeacherRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final AcademicYearRepository academicYears = mock(AcademicYearRepository.class);
    private final AuditService audit=mock(AuditService.class);
    private final CourseController controller = new CourseController(courses, teachers, enrollments, academicYears,audit);

    @Test
    void statusReturnsCourseWithUpdatedActivity() {
        Course course = Course.builder()
                .id(1L).codigo("MAT").nombre("Matemática")
                .grado("Primero").seccion("A").activo(true).build();
        when(courses.findById(1L)).thenReturn(Optional.of(course));
        when(courses.save(course)).thenReturn(course);

        CourseController.CourseDto result = controller.status(1L, false);

        assertFalse(course.isActivo());
        assertFalse(result.activo());
        verify(courses).save(course);
    }

    @Test
    void statusRejectsMissingCourse() {
        when(courses.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> controller.status(99L, false));
        verifyNoInteractions(enrollments);
    }

    @Test
    void updatingCourseWithLegacyRequestPreservesWeeklyHoursAndTutorAssignment() {
        var year=AcademicYear.builder().id(2L).year(2026).build();
        var course=Course.builder().id(3L).codigo("MAT").nombre("Matemática")
                .academicYear(year).weeklyHours(5).tutor(true).build();
        when(courses.findById(3L)).thenReturn(Optional.of(course));
        when(academicYears.findById(2L)).thenReturn(Optional.of(year));
        when(courses.save(course)).thenReturn(course);

        controller.update(3L,new CourseController.SaveCourse("MAT","Matemática","Primero",
                "A",null,null,2L,null,null));

        assertEquals(5,course.getWeeklyHours());
        assertEquals(true,course.isTutor());
    }

    @Test
    void teacherCourseStudentListDoesNotExposePersonalContactDetails() {
        var teacher=Teacher.builder().id(8L).activo(true).build();
        var course=Course.builder().id(10L).teacher(teacher).build();
        var student=Student.builder().id(4L).codigo("ST-4").dni("12345678")
                .nombres("Estudiante").apellidos("Prueba").fechaNacimiento(LocalDate.of(2010,1,1))
                .email("student@example.test").direccion("Dirección").telefono("900000000").build();
        var enrollment=Enrollment.builder().student(student).course(course).activo(true).build();
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        when(teachers.findByUser_Username("teacher")).thenReturn(Optional.of(teacher));
        when(enrollments.findByCourse_IdAndActivoTrue(10L)).thenReturn(List.of(enrollment));
        var auth=new UsernamePasswordAuthenticationToken("teacher",null,
                List.of(new SimpleGrantedAuthority("ROLE_DOCENTE")));

        var result=controller.students(10L,auth).get(0);

        assertNull(result.dni());
        assertNull(result.fechaNacimiento());
        assertNull(result.email());
        assertNull(result.direccion());
        assertNull(result.telefono());
    }

    @Test
    void teacherCoursePageOnlyContainsAssignedCourses() {
        var teacher=Teacher.builder().id(8L).build();
        var assigned=Course.builder().id(10L).codigo("MAT").nombre("Matemática").teacher(teacher).activo(true).build();
        when(teachers.findByUser_Username("teacher")).thenReturn(Optional.of(teacher));
        when(courses.findByTeacher_IdAndActivoTrue(8L)).thenReturn(List.of(assigned));
        var auth=new UsernamePasswordAuthenticationToken("teacher",null,
                List.of(new SimpleGrantedAuthority("ROLE_DOCENTE")));

        var result=controller.page(null,null,PageRequest.of(0,20),auth);

        org.junit.jupiter.api.Assertions.assertEquals(List.of(10L),result.getContent().stream()
                .map(CourseController.CourseDto::id).toList());
    }
}
