package pe.edu.blenkir.ssacb.reporting;

import pe.edu.blenkir.ssacb.attendance.Attendance;
import pe.edu.blenkir.ssacb.attendance.AttendanceRepository;
import pe.edu.blenkir.ssacb.competency.CompetencyResultRepository;
import pe.edu.blenkir.ssacb.enrollment.EnrollmentRepository;
import pe.edu.blenkir.ssacb.evaluation.EvaluationRepository;
import pe.edu.blenkir.ssacb.period.AcademicPeriodRepository;
import pe.edu.blenkir.ssacb.staff.Teacher;
import pe.edu.blenkir.ssacb.staff.TeacherRepository;
import pe.edu.blenkir.ssacb.year.AcademicYear;
import pe.edu.blenkir.ssacb.year.AcademicYearRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AcademicReportServiceTest {
    private AcademicYearRepository years;
    private AcademicPeriodRepository periods;
    private EnrollmentRepository enrollments;
    private EvaluationRepository evaluations;
    private CompetencyResultRepository competencies;
    private AttendanceRepository attendance;
    private TeacherRepository teachers;
    private AcademicReportService service;

    @BeforeEach
    void setUp() {
        years = mock(AcademicYearRepository.class);
        periods = mock(AcademicPeriodRepository.class);
        enrollments = mock(EnrollmentRepository.class);
        evaluations = mock(EvaluationRepository.class);
        competencies = mock(CompetencyResultRepository.class);
        attendance = mock(AttendanceRepository.class);
        teachers = mock(TeacherRepository.class);
        service = new AcademicReportService(years, periods, enrollments, evaluations, competencies,
                attendance, teachers);
    }

    @Test
    void buildsPagedWeightedReportAndHidesDniForTeacher() {
        AcademicYear year = AcademicYear.builder().id(1L).year(2026)
                .startDate(LocalDate.of(2026, 3, 1)).endDate(LocalDate.of(2026, 12, 31))
                .rankingMethod(AcademicYear.RankingMethod.WEIGHTED).build();
        when(years.findById(1L)).thenReturn(Optional.of(year));
        when(teachers.findByUser_Username("teacher"))
                .thenReturn(Optional.of(Teacher.builder().id(22L).activo(true).build()));
        when(enrollments.findAcademicReportRows(eq(1L),isNull(),isNull(),isNull(),isNull(),eq(22L),any()))
                .thenReturn(new PageImpl<>(java.util.Objects.requireNonNull(List.of(baseRow()))));
        when(evaluations.findAcademicReportGrades(1L,null,List.of(10L),List.of(20L)))
                .thenReturn(List.of(gradeRow(10L,20L,101L,1,10.0),gradeRow(10L,20L,102L,3,20.0)));
        when(competencies.findAcademicReportCompetencies(1L,null,List.of(10L),List.of(20L)))
                .thenReturn(List.of());
        when(attendance.findAcademicReportAttendance(eq(List.of(10L)),eq(List.of(20L)),
                eq(year.getStartDate()),eq(year.getEndDate()),eq(Attendance.Estado.PRESENTE),
                eq(Attendance.Estado.AUSENTE),eq(Attendance.Estado.TARDANZA),
                eq(Attendance.Estado.JUSTIFICADO)))
                .thenReturn(List.of(attendanceRow()));

        var result=service.report(1L,null,null,null,null,null,null,"teacher",true,false,
                PageRequest.of(0,50));

        var row=result.getContent().get(0);
        assertNull(row.dni());
        assertEquals(17.5,row.average(),0.001);
        assertEquals("COMPLETE",row.evaluationStatus());
        assertEquals(1,row.attendance().total());
        assertEquals(100.0,row.attendance().attendancePercent(),0.001);
    }

    private static EnrollmentRepository.AcademicReportBaseRow baseRow(){
        return new EnrollmentRepository.AcademicReportBaseRow(){
            public Long getStudentId(){return 10L;}
            public String getDni(){return "12345678";}
            public String getStudentCode(){return "S-10";}
            public String getFirstName(){return "Ana";}
            public String getLastName(){return "Alva";}
            public boolean getStudentActive(){return true;}
            public Long getCourseId(){return 20L;}
            public String getCourseName(){return "Matemática";}
            public String getGrade(){return "1";}
            public String getSection(){return "A";}
            public String getTeacherName(){return "Docente";}
            public boolean getEnrollmentActive(){return true;}
        };
    }

    private static EvaluationRepository.AcademicReportGradeRow gradeRow(Long studentId,Long courseId,
            Long evaluationId,Integer weight,Double score){
        return new EvaluationRepository.AcademicReportGradeRow(){
            public Long getStudentId(){return studentId;}
            public Long getCourseId(){return courseId;}
            public Long getEvaluationId(){return evaluationId;}
            public String getEvaluationName(){return "Evaluación";}
            public String getEvaluationType(){return "Prueba";}
            public LocalDate getEvaluationDate(){return LocalDate.of(2026,5,1);}
            public Integer getWeight(){return weight;}
            public Double getScore(){return score;}
        };
    }

    private static AttendanceRepository.AcademicReportAttendanceRow attendanceRow(){
        return new AttendanceRepository.AcademicReportAttendanceRow(){
            public Long getStudentId(){return 10L;}
            public Long getCourseId(){return 20L;}
            public Long getTotal(){return 1L;}
            public Long getPresent(){return 0L;}
            public Long getAbsent(){return 0L;}
            public Long getTardy(){return 1L;}
            public Long getJustified(){return 0L;}
        };
    }
}
