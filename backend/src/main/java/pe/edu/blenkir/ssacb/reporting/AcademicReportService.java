package pe.edu.blenkir.ssacb.reporting;

import pe.edu.blenkir.ssacb.attendance.Attendance;
import pe.edu.blenkir.ssacb.attendance.AttendanceRepository;
import pe.edu.blenkir.ssacb.competency.CompetencyResultRepository;
import pe.edu.blenkir.ssacb.enrollment.EnrollmentRepository;
import pe.edu.blenkir.ssacb.evaluation.EvaluationRepository;
import pe.edu.blenkir.ssacb.period.AcademicPeriod;
import pe.edu.blenkir.ssacb.period.AcademicPeriodRepository;
import pe.edu.blenkir.ssacb.staff.TeacherRepository;
import pe.edu.blenkir.ssacb.year.AcademicYear;
import pe.edu.blenkir.ssacb.year.AcademicYearRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class AcademicReportService {
    private final AcademicYearRepository years;
    private final AcademicPeriodRepository periods;
    private final EnrollmentRepository enrollments;
    private final EvaluationRepository evaluations;
    private final CompetencyResultRepository competencies;
    private final AttendanceRepository attendance;
    private final TeacherRepository teachers;

    public AcademicReportService(AcademicYearRepository years, AcademicPeriodRepository periods,
            EnrollmentRepository enrollments, EvaluationRepository evaluations,
            CompetencyResultRepository competencies, AttendanceRepository attendance,
            TeacherRepository teachers) {
        this.years = years;
        this.periods = periods;
        this.enrollments = enrollments;
        this.evaluations = evaluations;
        this.competencies = competencies;
        this.attendance = attendance;
        this.teachers = teachers;
    }

    public record NumericEvaluation(Long id, String name, String type, LocalDate date,
                                    Integer weight, Double score) {}
    public record CompetencyOutcome(String competency, String period, String level, String conclusion,
                                    String strengths, String difficulties, String recommendations) {}
    public record AttendanceSummary(long total, long present, long absent, long tardy,
                                    long justified, Double attendancePercent) {}
    public record AcademicReportRow(Long studentId, String dni, String studentCode, String firstName,
            String lastName, boolean studentActive, String grade, String section, Long courseId,
            String courseName, String teacherName, boolean enrollmentActive, Double average,
            int evaluationCount, int missingGrades, int invalidWeights, String evaluationStatus,
            List<NumericEvaluation> evaluations, List<CompetencyOutcome> competencies,
            AttendanceSummary attendance) {}

    private record Key(Long studentId, Long courseId) {}
    private record EvaluationSummary(Double average, int missing, int invalidWeights, int count,
                                     List<NumericEvaluation> rows) {}

    @Transactional(readOnly = true)
    public Page<AcademicReportRow> report(Long yearId, Long periodId, String grade, String section,
            Long courseId, Long requestedTeacherId, Boolean enrollmentActive, String username, boolean teacher,
            boolean includeDni, Pageable pageable) {
        AcademicYear year = years.findById(java.util.Objects.requireNonNull(yearId))
                .orElseThrow(() -> new IllegalArgumentException("Año escolar no encontrado."));
        AcademicPeriod selectedPeriod = null;
        if (periodId != null) {
            selectedPeriod = periods.findById(periodId)
                    .filter(period -> Objects.equals(period.getAcademicYear().getId(), yearId))
                    .orElseThrow(() -> new IllegalArgumentException("El periodo no pertenece al año escolar seleccionado."));
        }
        Long teacherId = null;
        if (teacher) {
            Long currentTeacherId = teachers.findByUser_Username(username).filter(t -> t.isActivo())
                    .orElseThrow(() -> new IllegalArgumentException("No se encontró un docente activo para el usuario."))
                    .getId();
            if (requestedTeacherId != null && !Objects.equals(requestedTeacherId, currentTeacherId)) {
                throw new IllegalArgumentException("El docente solo puede consultar sus propios cursos.");
            }
            teacherId = currentTeacherId;
        } else {
            teacherId = requestedTeacherId;
        }
        Page<EnrollmentRepository.AcademicReportBaseRow> base = enrollments.findAcademicReportRows(
                yearId, grade, section, courseId, enrollmentActive, teacherId, pageable);
        if (base.isEmpty()) return Page.empty(base.getPageable());

        List<Long> studentIds = base.getContent().stream()
                .map(row->java.util.Objects.requireNonNull(row).getStudentId()).distinct().toList();
        List<Long> courseIds = base.getContent().stream()
                .map(row->java.util.Objects.requireNonNull(row).getCourseId()).distinct().toList();
        Map<Key, List<NumericEvaluation>> gradesByEnrollment = new HashMap<>();
        for (var row : evaluations.findAcademicReportGrades(yearId, periodId, studentIds, courseIds)) {
            Key key = new Key(row.getStudentId(), row.getCourseId());
            gradesByEnrollment.computeIfAbsent(key, ignored -> new ArrayList<>()).add(
                    new NumericEvaluation(row.getEvaluationId(), row.getEvaluationName(),
                            row.getEvaluationType(), row.getEvaluationDate(), row.getWeight(), row.getScore()));
        }
        Map<Key, List<CompetencyOutcome>> competenciesByEnrollment = new HashMap<>();
        for (var row : competencies.findAcademicReportCompetencies(yearId, periodId, studentIds, courseIds)) {
            Key key = new Key(row.getStudentId(), row.getCourseId());
            competenciesByEnrollment.computeIfAbsent(key, ignored -> new ArrayList<>()).add(
                    new CompetencyOutcome(row.getCompetencyName(), row.getPeriodName(), row.getLevel(),
                            row.getConclusion(), row.getStrengths(), row.getDifficulties(), row.getRecommendations()));
        }
        LocalDate start = selectedPeriod == null ? year.getStartDate() : selectedPeriod.getStartDate();
        LocalDate end = selectedPeriod == null ? year.getEndDate() : selectedPeriod.getEndDate();
        Map<Key, AttendanceSummary> attendanceByEnrollment = new HashMap<>();
        for (var row : attendance.findAcademicReportAttendance(studentIds, courseIds, start, end,
                Attendance.Estado.PRESENTE, Attendance.Estado.AUSENTE,
                Attendance.Estado.TARDANZA, Attendance.Estado.JUSTIFICADO)) {
            long total = zero(row.getTotal());
            long present = zero(row.getPresent());
            long absent = zero(row.getAbsent());
            long tardy = zero(row.getTardy());
            long justified = zero(row.getJustified());
            double percent = total == 0 ? 0 : (present + tardy + justified) * 100.0 / total;
            attendanceByEnrollment.put(new Key(row.getStudentId(), row.getCourseId()),
                    new AttendanceSummary(total, present, absent, tardy, justified, rounded(percent)));
        }

        Map<Key, EvaluationSummary> evaluationSummaries = gradesByEnrollment.entrySet().stream()
                .collect(Collectors.toMap(entry->java.util.Objects.requireNonNull(entry).getKey(),
                        entry -> evaluationSummary(entry.getValue(), year.getRankingMethod())));
        return base.map(row -> {
            Key key = new Key(row.getStudentId(), row.getCourseId());
            EvaluationSummary summary = evaluationSummaries.getOrDefault(key,
                    new EvaluationSummary(null, 0, 0, 0, List.of()));
            String evaluationStatus = summary.count() == 0 ? "NOT_EVALUATED"
                    : summary.missing() > 0 || summary.invalidWeights() > 0 ? "INCOMPLETE" : "COMPLETE";
            return new AcademicReportRow(row.getStudentId(), includeDni ? row.getDni() : null,
                    row.getStudentCode(), row.getFirstName(), row.getLastName(), row.getStudentActive(),
                    row.getGrade(), row.getSection(), row.getCourseId(), row.getCourseName(),
                    row.getTeacherName(), row.getEnrollmentActive(), summary.average(), summary.count(),
                    summary.missing(), summary.invalidWeights(), evaluationStatus, summary.rows(),
                    competenciesByEnrollment.getOrDefault(key, List.of()),
                    attendanceByEnrollment.getOrDefault(key, new AttendanceSummary(0, 0, 0, 0, 0, null)));
        });
    }

    private static EvaluationSummary evaluationSummary(List<NumericEvaluation> rows,
                                                       AcademicYear.RankingMethod method) {
        int missing = (int) rows.stream().filter(row -> row.score() == null).count();
        int invalidWeight = method == AcademicYear.RankingMethod.WEIGHTED
                ? (int) rows.stream().filter(row -> row.weight() == null || row.weight() <= 0).count()
                : 0;
        Double average = null;
        if (!rows.isEmpty() && missing == 0 && invalidWeight == 0) {
            if (method == AcademicYear.RankingMethod.WEIGHTED) {
                double weightSum = rows.stream().mapToInt(row->java.util.Objects.requireNonNull(row).weight()).sum();
                double weightedSum = rows.stream().mapToDouble(row -> row.score() * row.weight()).sum();
                average = rounded(weightedSum / weightSum);
            } else {
                average = rounded(rows.stream().mapToDouble(row->java.util.Objects.requireNonNull(row).score()).average().orElseThrow());
            }
        }
        return new EvaluationSummary(average, missing, invalidWeight, rows.size(), List.copyOf(rows));
    }

    private static long zero(Long value) {
        return value == null ? 0 : value;
    }

    private static double rounded(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
