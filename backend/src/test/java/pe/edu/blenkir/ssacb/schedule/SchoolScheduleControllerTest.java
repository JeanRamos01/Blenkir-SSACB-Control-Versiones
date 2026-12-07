package pe.edu.blenkir.ssacb.schedule;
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
import pe.edu.blenkir.ssacb.common.ConflictException;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class SchoolScheduleControllerTest {
    private final SchoolScheduleRepository schedules=mock(SchoolScheduleRepository.class);
    private final CourseRepository courses=mock(CourseRepository.class);
    private final TeacherRepository teachers=mock(TeacherRepository.class);
    private final StudentRepository students=mock(StudentRepository.class);
    private final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    private final AuditService audit=mock(AuditService.class);
    private final SchoolScheduleController controller=new SchoolScheduleController(
            schedules,courses,teachers,students,enrollments,audit);
    private final UsernamePasswordAuthenticationToken auth=
            new UsernamePasswordAuthenticationToken("admin",null);

    @Test
    void rejectsTeacherTimeConflict(){
        var teacherA=Teacher.builder().id(1L).nombres("Ana").apellidos("Rojas").activo(true).build();
        var courseA=Course.builder().id(10L).nombre("Matemática").grado("Primero").seccion("A").teacher(teacherA).build();
        var courseB=Course.builder().id(11L).nombre("Comunicación").grado("Primero").seccion("B").teacher(teacherA).build();
        var existing=SchoolSchedule.builder().id(5L).course(courseA).diaSemana(1)
                .horaInicio(LocalTime.of(8,0)).horaFin(LocalTime.of(9,0)).build();
        when(courses.findById(11L)).thenReturn(Optional.of(courseB));
        when(schedules.findAllByOrderByDiaSemanaAscHoraInicioAsc()).thenReturn(List.of(existing));

        var request=new SchoolScheduleController.ScheduleRequest(11L,1,
                LocalTime.of(8,30),LocalTime.of(9,30),"A1",null);

        assertThrows(IllegalArgumentException.class,()->controller.create(request,auth));
        verifyNoInteractions(audit);
    }

    @Test
    void rejectsInvalidTimeRange(){
        var request=new SchoolScheduleController.ScheduleRequest(11L,1,
                LocalTime.of(10,0),LocalTime.of(9,0),"A1",null);
        assertThrows(IllegalArgumentException.class,()->controller.create(request,auth));
        verifyNoInteractions(courses,schedules,audit);
    }

    @SuppressWarnings("null")
    @Test
    void rejectsScheduleUpdateFromAnOldVersion(){
        var existing=SchoolSchedule.builder().id(5L)
                .course(Course.builder().id(10L).build()).version(4L).build();
        when(schedules.findById(5L)).thenReturn(Optional.of(existing));
        var request=new SchoolScheduleController.ScheduleRequest(10L,1,
                LocalTime.of(8,0),LocalTime.of(9,0),"A1",3L);

        assertThrows(ConflictException.class,()->controller.update(5L,request,auth));
        verifyNoInteractions(courses);
        verify(schedules,never()).save(any());
    }
}
