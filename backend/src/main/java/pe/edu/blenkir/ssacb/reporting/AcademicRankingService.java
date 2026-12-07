package pe.edu.blenkir.ssacb.reporting;

import pe.edu.blenkir.ssacb.enrollment.EnrollmentRepository;
import pe.edu.blenkir.ssacb.period.AcademicPeriod;
import pe.edu.blenkir.ssacb.period.AcademicPeriodRepository;
import pe.edu.blenkir.ssacb.staff.TeacherRepository;
import pe.edu.blenkir.ssacb.year.AcademicYear;
import pe.edu.blenkir.ssacb.year.AcademicYearRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class AcademicRankingService {
    private final AcademicYearRepository years;
    private final AcademicPeriodRepository periods;
    private final EnrollmentRepository enrollments;
    private final TeacherRepository teachers;

    public AcademicRankingService(AcademicYearRepository years, AcademicPeriodRepository periods,
                                  EnrollmentRepository enrollments, TeacherRepository teachers) {
        this.years = years;
        this.periods = periods;
        this.enrollments = enrollments;
        this.teachers = teachers;
    }

    public record CoursePerformance(Long courseId, String courseName, Double average,
                                     int evaluationCount, int missingGrades, boolean complete) {}

    public record StudentRanking(Long studentId, String studentCode, String dni, String firstName,
                                String lastName, String grade, String section, Double average,
                                Integer position, String status, List<CoursePerformance> courses) {}

    public record RankingResponse(Long academicYearId, Integer academicYear, Long periodId,
                                  String method, String status, long total, int page, int size,
                                  List<StudentRanking> items) {}

    @Transactional(readOnly = true)
    public RankingResponse rank(Long yearId, Long periodId, String grade, String section,
                                Long courseId, String username, boolean teacher,
                                boolean includeDni, int page, int size) {
        if (grade == null && courseId == null) {
            throw new IllegalArgumentException("Indique el grado o un curso para limitar el ranking.");
        }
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
            var assignedTeacher = teachers.findByUser_Username(username)
                    .filter(t -> t.isActivo())
                    .orElseThrow(() -> new IllegalArgumentException("No se encontró un docente activo para el usuario."));
            teacherId = assignedTeacher.getId();
        }

        List<AcademicPeriod> yearPeriods = periods.findByAcademicYear_IdOrderByNumberAsc(yearId);
        boolean provisional = selectedPeriod != null
                ? selectedPeriod.getStatus() != AcademicPeriod.Status.CLOSED
                : yearPeriods.isEmpty() || yearPeriods.stream().anyMatch(p -> p.getStatus() != AcademicPeriod.Status.CLOSED);

        Map<Long, StudentAccumulator> studentsById = new LinkedHashMap<>();
        for (EnrollmentRepository.RankingRow row : enrollments.findRankingRows(
                yearId, periodId, grade, section, courseId, teacherId)) {
            StudentAccumulator student = studentsById.computeIfAbsent(row.getStudentId(),
                    ignored -> new StudentAccumulator(row));
            CourseAccumulator course = student.courses.computeIfAbsent(row.getCourseId(),
                    ignored -> new CourseAccumulator(row.getCourseId(), row.getCourseName(), year.getRankingMethod()));
            course.add(row, year.getRankingMethod());
        }

        List<StudentRanking> complete = new ArrayList<>();
        List<StudentRanking> all = new ArrayList<>();
        for (StudentAccumulator student : studentsById.values()) {
            List<CoursePerformance> coursePerformances = student.courses.values().stream()
                    .map(course->java.util.Objects.requireNonNull(course).result()).toList();
            boolean studentComplete = !coursePerformances.isEmpty()
                    && coursePerformances.stream().allMatch(course->java.util.Objects.requireNonNull(course).complete());
            Double average = studentComplete
                    ? rounded(coursePerformances.stream().mapToDouble(course->java.util.Objects.requireNonNull(course).average()).average().orElseThrow())
                    : null;
            all.add(new StudentRanking(student.id, student.code, includeDni ? student.dni : null,
                    student.firstName, student.lastName, student.grade, student.section, average,
                    null, studentComplete ? (provisional ? "PROVISIONAL" : "FINAL") : "INCOMPLETE",
                    coursePerformances));
        }

        all.sort(Comparator.comparing((StudentRanking student)->java.util.Objects.requireNonNull(student).average(),
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(student->java.util.Objects.requireNonNull(student).lastName(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(student->java.util.Objects.requireNonNull(student).firstName(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(student->java.util.Objects.requireNonNull(student).studentId()));
        Integer position = null;
        Double previousAverage = null;
        int rankedCount = 0;
        for (int i = 0; i < all.size(); i++) {
            StudentRanking item = all.get(i);
            if (item.average() == null) continue;
            rankedCount++;
            if (!Objects.equals(previousAverage, item.average())) position = rankedCount;
            previousAverage = item.average();
            complete.add(new StudentRanking(item.studentId(), item.studentCode(), item.dni(),
                    item.firstName(), item.lastName(), item.grade(), item.section(), item.average(),
                    position, item.status(), item.courses()));
        }

        Map<Long, StudentRanking> rankedById = new LinkedHashMap<>();
        complete.forEach(item -> rankedById.put(item.studentId(), item));
        List<StudentRanking> withPositions = all.stream()
                .map(item -> rankedById.getOrDefault(item.studentId(), item)).toList();
        int start = Math.min(page * size, withPositions.size());
        int end = Math.min(start + size, withPositions.size());
        String resultStatus = provisional ? "PROVISIONAL" : "FINAL";
        return new RankingResponse(year.getId(), year.getYear(), periodId,
                year.getRankingMethod().name(), resultStatus, withPositions.size(), page, size,
                withPositions.subList(start, end));
    }

    private static Double rounded(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static final class StudentAccumulator {
        private final Long id;
        private final String code;
        private final String dni;
        private final String firstName;
        private final String lastName;
        private final String grade;
        private final String section;
        private final Map<Long, CourseAccumulator> courses = new LinkedHashMap<>();

        private StudentAccumulator(EnrollmentRepository.RankingRow row) {
            id = row.getStudentId();
            code = row.getStudentCode();
            dni = row.getDni();
            firstName = row.getFirstName();
            lastName = row.getLastName();
            grade = row.getGrade();
            section = row.getSection();
        }
    }

    private static final class CourseAccumulator {
        private final Long id;
        private final String name;
        private final AcademicYear.RankingMethod method;
        private int evaluationCount;
        private int missingGrades;
        private double weightedSum;
        private int totalWeight;
        private double sum;
        private boolean invalidWeight;

        private CourseAccumulator(Long id, String name, AcademicYear.RankingMethod method) {
            this.id = id;
            this.name = name;
            this.method = method;
        }

        private void add(EnrollmentRepository.RankingRow row, AcademicYear.RankingMethod method) {
            if (row.getEvaluationId() == null) return;
            evaluationCount++;
            if (row.getScore() == null) {
                missingGrades++;
                return;
            }
            sum += row.getScore();
            if (method == AcademicYear.RankingMethod.ARITHMETIC) return;
            Integer weight = row.getEvaluationWeight();
            if (weight == null || weight <= 0) {
                invalidWeight = true;
                return;
            }
            weightedSum += row.getScore() * weight;
            totalWeight += weight;
        }

        private CoursePerformance result() {
            boolean complete = evaluationCount > 0 && missingGrades == 0 && !invalidWeight;
            Double average = null;
            if (complete) {
                average = method == AcademicYear.RankingMethod.WEIGHTED
                        ? rounded(weightedSum / totalWeight)
                        : rounded(sum / evaluationCount);
            }
            return new CoursePerformance(id, name, average, evaluationCount, missingGrades, complete);
        }
    }
}
