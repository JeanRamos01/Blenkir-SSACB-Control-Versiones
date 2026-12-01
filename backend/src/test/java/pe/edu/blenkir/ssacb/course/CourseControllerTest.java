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

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

@SuppressWarnings("null")
class CourseControllerTest {
    private final CourseRepository courses = mock(CourseRepository.class);
    private final TeacherRepository teachers = mock(TeacherRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final AcademicYearRepository academicYears = mock(AcademicYearRepository.class);
    private final CourseController controller = new CourseController(courses, teachers, enrollments, academicYears);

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
}
