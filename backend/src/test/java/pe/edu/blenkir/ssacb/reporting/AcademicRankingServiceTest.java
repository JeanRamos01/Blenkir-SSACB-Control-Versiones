package pe.edu.blenkir.ssacb.reporting;

import pe.edu.blenkir.ssacb.enrollment.EnrollmentRepository;
import pe.edu.blenkir.ssacb.period.AcademicPeriod;
import pe.edu.blenkir.ssacb.period.AcademicPeriodRepository;
import pe.edu.blenkir.ssacb.staff.Teacher;
import pe.edu.blenkir.ssacb.staff.TeacherRepository;
import pe.edu.blenkir.ssacb.year.AcademicYear;
import pe.edu.blenkir.ssacb.year.AcademicYearRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AcademicRankingServiceTest {
    private AcademicYearRepository years;
    private AcademicPeriodRepository periods;
    private EnrollmentRepository enrollments;
    private TeacherRepository teachers;
    private AcademicRankingService service;

    @BeforeEach
    void setUp() {
        years = mock(AcademicYearRepository.class);
        periods = mock(AcademicPeriodRepository.class);
        enrollments = mock(EnrollmentRepository.class);
        teachers = mock(TeacherRepository.class);
        service = new AcademicRankingService(years, periods, enrollments, teachers);
    }

    @Test
    void computesWeightedCourseAverageAndOmitsIncompleteStudentFromPosition() {
        AcademicYear year = year(AcademicYear.RankingMethod.WEIGHTED);
        when(years.findById(1L)).thenReturn(Optional.of(year));
        when(periods.findByAcademicYear_IdOrderByNumberAsc(1L))
                .thenReturn(List.of(period(AcademicPeriod.Status.CLOSED)));
        when(enrollments.findRankingRows(1L, null, "1", "A", null, null)).thenReturn(List.of(
                row(1L, "01", "Ana", "Alva", 10L, 1, 10.0, "Matemática"),
                row(1L, "01", "Ana", "Alva", 11L, 3, 20.0, "Matemática"),
                row(2L, "02", "Luis", "Zea", 10L, 1, 12.0, "Matemática"),
                row(2L, "02", "Luis", "Zea", 11L, 3, null, "Matemática")
        ));

        var result = service.rank(1L, null, "1", "A", null, "admin", false, true, 0, 50);

        assertEquals(2, result.total());
        assertEquals(17.5, result.items().get(0).average(), 0.001);
        assertEquals(1, result.items().get(0).position());
        assertEquals("FINAL", result.items().get(0).status());
        assertEquals("INCOMPLETE", result.items().get(1).status());
        assertNull(result.items().get(1).average());
        assertNull(result.items().get(1).position());
    }

    @Test
    void marksOpenPeriodResultsProvisionalAndHidesDniForTeacher() {
        AcademicYear year = year(AcademicYear.RankingMethod.ARITHMETIC);
        AcademicPeriod period = period(AcademicPeriod.Status.OPEN);
        period.setId(7L);
        period.setAcademicYear(year);
        when(teachers.findByUser_Username("teacher")).thenReturn(Optional.of(Teacher.builder().id(22L).activo(true).build()));
        when(years.findById(1L)).thenReturn(Optional.of(year));
        when(periods.findById(7L)).thenReturn(Optional.of(period));
        when(periods.findByAcademicYear_IdOrderByNumberAsc(1L)).thenReturn(List.of(period));
        when(enrollments.findRankingRows(1L, 7L, "1", "A", null, 22L)).thenReturn(List.of(
                row(1L, "01", "Ana", "Alva", 10L, 20, 10.0, "Matemática"),
                row(1L, "01", "Ana", "Alva", 11L, 80, 20.0, "Matemática")
        ));
        var result = service.rank(1L, 7L, "1", "A", null, "teacher", true, false, 0, 50);

        assertEquals("PROVISIONAL", result.status());
        assertEquals(15.0, result.items().get(0).average(), 0.001);
        assertNull(result.items().get(0).dni());
    }

    private static AcademicYear year(AcademicYear.RankingMethod method) {
        AcademicYear year = AcademicYear.builder().id(1L).year(2026).rankingMethod(method).build();
        return year;
    }

    private static AcademicPeriod period(AcademicPeriod.Status status) {
        return AcademicPeriod.builder().id(3L).number(1).name("Periodo 1")
                .status(status).build();
    }

    private static EnrollmentRepository.RankingRow row(Long studentId, String code, String firstName,
            String lastName, Long evaluationId, Integer weight, Double score, String course) {
        return new EnrollmentRepository.RankingRow() {
            public Long getStudentId() { return studentId; }
            public String getDni() { return "12345678"; }
            public String getStudentCode() { return code; }
            public String getFirstName() { return firstName; }
            public String getLastName() { return lastName; }
            public String getGrade() { return "1"; }
            public String getSection() { return "A"; }
            public Long getCourseId() { return 100L; }
            public String getCourseName() { return course; }
            public Long getEvaluationId() { return evaluationId; }
            public Integer getEvaluationWeight() { return weight; }
            public Double getScore() { return score; }
            public Long getEvaluationPeriodId() { return 7L; }
            public AcademicPeriod.Status getPeriodStatus() { return AcademicPeriod.Status.OPEN; }
        };
    }
}
