package pe.edu.blenkir.ssacb.period;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.blenkir.ssacb.common.*;
import pe.edu.blenkir.ssacb.competency.*;
import pe.edu.blenkir.ssacb.course.*;
import pe.edu.blenkir.ssacb.enrollment.*;
import pe.edu.blenkir.ssacb.evaluation.*;
import pe.edu.blenkir.ssacb.grade.*;
import pe.edu.blenkir.ssacb.staff.*;
import pe.edu.blenkir.ssacb.student.*;
import pe.edu.blenkir.ssacb.year.*;

import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SuppressWarnings("null")
class AcademicPeriodWorkflowServiceTest {
    private final AcademicPeriodRepository periods=mock(AcademicPeriodRepository.class);
    private final AcademicPeriodCourseSubmissionRepository submissions=mock(AcademicPeriodCourseSubmissionRepository.class);
    private final AcademicPeriodSnapshotRepository snapshots=mock(AcademicPeriodSnapshotRepository.class);
    private final CourseRepository courses=mock(CourseRepository.class);
    private final TeacherRepository teachers=mock(TeacherRepository.class);
    private final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    private final EvaluationRepository evaluations=mock(EvaluationRepository.class);
    private final GradeRepository grades=mock(GradeRepository.class);
    private final CompetencyRepository competencies=mock(CompetencyRepository.class);
    private final CompetencyResultRepository results=mock(CompetencyResultRepository.class);
    private final AuditService audit=mock(AuditService.class);
    private final AcademicPeriodWorkflowService workflow=new AcademicPeriodWorkflowService(periods,
            submissions,snapshots,courses,teachers,enrollments,evaluations,grades,competencies,results,
            audit,new ObjectMapper());

    private AcademicYear year;
    private AcademicPeriod period;
    private Course course;
    private Teacher teacher;

    @BeforeEach
    void setUp(){
        year=AcademicYear.builder().id(10L).year(2026).build();
        period=AcademicPeriod.builder().id(4L).academicYear(year).name("Periodo 1")
                .status(AcademicPeriod.Status.OPEN).startDate(LocalDate.of(2026,3,1))
                .endDate(LocalDate.of(2026,5,31)).build();
        teacher=Teacher.builder().id(7L).nombres("Ana").apellidos("Docente").activo(true).build();
        course=Course.builder().id(2L).nombre("Comunicación").academicYear(year)
                .teacher(teacher).activo(true).build();
        when(periods.findByIdForUpdate(4L)).thenReturn(Optional.of(period));
        when(courses.findByAcademicYear_IdAndActivoTrue(10L)).thenReturn(List.of(course));
        when(enrollments.findByCourse_IdAndActivoTrue(2L)).thenReturn(List.of());
        when(evaluations.findByCourse_IdAndAcademicPeriod_Id(2L,4L)).thenReturn(List.of());
        when(competencies.findByCourse_IdAndActivoTrue(2L)).thenReturn(List.of());
        when(results.findByAcademicPeriod_Id(4L)).thenReturn(List.of());
    }

    @Test
    void refusesToCloseUntilEveryCourseIsConfirmed(){
        when(submissions.findByAcademicPeriod_IdAndCurrentTrue(4L)).thenReturn(List.of());

        assertThrows(ConflictException.class,()->workflow.close(4L,"admin","Revisión"));

        assertEquals(AcademicPeriod.Status.OPEN,period.getStatus());
        verify(periods,never()).saveAndFlush(any());
        verify(snapshots,never()).save(any());
    }

    @Test
    void successfulCloseSnapshotsNumericGradesAndIncrementsRevision(){
        when(submissions.findByAcademicPeriod_IdAndCurrentTrue(4L)).thenReturn(List.of(
                AcademicPeriodCourseSubmission.builder().id(1L).academicPeriod(period).course(course)
                        .submittedBy("teacher").submittedAt(LocalDateTime.now()).current(true).build()));
        Student student=mock(Student.class);
        when(student.getId()).thenReturn(30L);
        Enrollment enrollment=mock(Enrollment.class);
        when(enrollment.getStudent()).thenReturn(student);
        when(enrollments.findByCourse_IdAndActivoTrue(2L)).thenReturn(List.of(enrollment));
        Evaluation evaluation=Evaluation.builder().id(12L).course(course).nombre("Control")
                .academicPeriod(period).build();
        when(evaluations.findByCourse_IdAndAcademicPeriod_Id(2L,4L)).thenReturn(List.of(evaluation));
        Grade grade=Grade.builder().id(22L).evaluation(evaluation).student(student).nota(17.5)
                .observacion("Logro esperado").build();
        when(grades.findByEvaluation_IdAndStudent_Id(12L,30L)).thenReturn(Optional.of(grade));
        when(grades.findByEvaluation_Id(12L)).thenReturn(List.of(grade));
        when(periods.saveAndFlush(any(AcademicPeriod.class))).thenAnswer(invocation->invocation.getArgument(0));
        when(snapshots.save(any(AcademicPeriodSnapshot.class))).thenAnswer(invocation->invocation.getArgument(0));

        workflow.close(4L,"admin","Cierre revisado");

        assertEquals(AcademicPeriod.Status.CLOSED,period.getStatus());
        assertEquals(1L,period.getClosureRevision());
        var captor=org.mockito.ArgumentCaptor.forClass(AcademicPeriodSnapshot.class);
        verify(snapshots).save(captor.capture());
        var snapshot=captor.getValue();
        assertEquals("NUMERIC",snapshot.getRecordType());
        assertEquals(1L,snapshot.getClosureRevision());
        assertTrue(snapshot.getValue().contains("\"nota\":17.5"));
        verify(audit).logChange(eq("admin"),eq("CERRAR_PERIODO"),eq("PERIODO_ACADEMICO"),
                eq(4L),any(),any(),eq("Cierre revisado"),eq("admin"));
    }

    @Test
    void reopeningInvalidatesCurrentConfirmationWithoutDeletingIt(){
        period.setStatus(AcademicPeriod.Status.CLOSED);
        period.setEndDate(LocalDate.now(ZoneId.of("America/Lima")).minusDays(1));
        period.setClosedBy("admin");
        period.setClosedAt(LocalDateTime.now());
        var submission=AcademicPeriodCourseSubmission.builder().id(1L).academicPeriod(period)
                .course(course).submittedBy("teacher").submittedAt(LocalDateTime.now()).current(true).build();
        when(submissions.findByAcademicPeriod_IdAndCurrentTrue(4L)).thenReturn(List.of(submission));
        when(periods.saveAndFlush(any(AcademicPeriod.class))).thenAnswer(invocation->invocation.getArgument(0));

        workflow.reopen(4L,"admin","Corrección autorizada");

        assertEquals(AcademicPeriod.Status.OPEN,period.getStatus());
        assertNull(period.getClosedAt());
        assertTrue(period.isWritable(LocalDate.now(ZoneId.of("America/Lima"))));
        assertFalse(submission.isCurrent());
        verify(submissions).findByAcademicPeriod_IdAndCurrentTrue(4L);
    }
}
