package pe.edu.blenkir.ssacb.reporting;

import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.blenkir.ssacb.competency.Competency;
import pe.edu.blenkir.ssacb.competency.CompetencyResult;
import pe.edu.blenkir.ssacb.competency.CompetencyResultRepository;
import pe.edu.blenkir.ssacb.course.Course;
import pe.edu.blenkir.ssacb.enrollment.Enrollment;
import pe.edu.blenkir.ssacb.enrollment.EnrollmentRepository;
import pe.edu.blenkir.ssacb.student.Student;
import pe.edu.blenkir.ssacb.student.StudentRepository;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExportControllerTest {
    private final StudentRepository students = mock(StudentRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final CompetencyResultRepository results = mock(CompetencyResultRepository.class);
    private final ExportController controller = new ExportController(students, enrollments, results);

    @Test
    void groupsAreUniqueAndSorted() {
        when(students.findAll()).thenReturn(List.of(
            student(1L, "11111111", "Segundo", "B"),
            student(2L, "22222222", "Primero", "A"),
            student(3L, "33333333", "Segundo", "B"),
            student(4L, "44444444", null, "A")
        ));

        assertEquals(List.of(
            new ExportController.ExportGroup("Primero", "A"),
            new ExportController.ExportGroup("Segundo", "B")
        ), controller.groups());
    }

    @Test
    void studentExcelContainsOnlyTheSelectedGroup() throws Exception {
        when(students.findAll()).thenReturn(List.of(
            student(1L, "11111111", "Primero", "A"),
            student(2L, "22222222", "Primero", "B")
        ));

        var response = controller.studentExcel("Primero", "A");
        try (var workbook = WorkbookFactory.create(new ByteArrayInputStream(response.getBody()))) {
            var sheet = workbook.getSheet("Padron");
            assertEquals(2, sheet.getPhysicalNumberOfRows());
            assertEquals("11111111", sheet.getRow(1).getCell(0).getStringCellValue());
            assertEquals("Primero", sheet.getRow(1).getCell(5).getStringCellValue());
            assertEquals("A", sheet.getRow(1).getCell(6).getStringCellValue());
        }
        assertEquals("padron_estudiantes_Primero_A.xlsx", response.getHeaders().getContentDisposition().getFilename());
    }

    @Test
    void enrollmentCsvRequiresBothStudentAndCourseToMatchTheSelectedGroup() {
        var target = student(1L, "11111111", "Primero", "A");
        var otherSection = student(2L, "22222222", "Primero", "B");
        var matchingCourse = course(10L, "MAT-A", "Matemática", "Primero", "A");
        var otherSectionCourse = course(11L, "MAT-B", "Matemática", "Primero", "B");
        when(students.findAll()).thenReturn(List.of(target, otherSection));
        when(enrollments.findAll()).thenReturn(List.of(
            enrollment(target, matchingCourse),
            enrollment(target, otherSectionCourse),
            enrollment(otherSection, matchingCourse)
        ));

        var response = controller.enrollmentCsv("Primero", "A");
        var csv = new String(response.getBody(), StandardCharsets.UTF_8);

        assertEquals(2, csv.lines().count());
        org.junit.jupiter.api.Assertions.assertTrue(csv.contains("\"11111111\",\"MAT-A\",\"Matemática\""));
        org.junit.jupiter.api.Assertions.assertFalse(csv.contains("22222222"));
        org.junit.jupiter.api.Assertions.assertFalse(csv.contains("MAT-B"));
    }

    @Test
    void competencyExcelExcludesResultsOutsideTheSelectedGroup() throws Exception {
        var target = student(1L, "11111111", "Primero", "A");
        var otherSection = student(2L, "22222222", "Primero", "B");
        var matchingCourse = course(10L, "MAT-A", "Matemática", "Primero", "A");
        var otherSectionCourse = course(11L, "MAT-B", "Matemática", "Primero", "B");
        var matchingCompetency = competency(20L, matchingCourse, "Resuelve problemas");
        var otherCompetency = competency(21L, otherSectionCourse, "Resuelve problemas");
        when(students.findAll()).thenReturn(List.of(target, otherSection));
        when(results.findAll()).thenReturn(List.of(
            result(target, matchingCompetency),
            result(target, otherCompetency),
            result(otherSection, matchingCompetency)
        ));

        var response = controller.competencyExcel("Primero", "A");
        try (var workbook = WorkbookFactory.create(new ByteArrayInputStream(response.getBody()))) {
            var sheet = workbook.getSheet("Logros");
            assertEquals(2, sheet.getPhysicalNumberOfRows());
            assertEquals("11111111", sheet.getRow(1).getCell(0).getStringCellValue());
            assertEquals("Apellido", sheet.getRow(1).getCell(1).getStringCellValue());
            assertEquals("Nombre", sheet.getRow(1).getCell(2).getStringCellValue());
            assertEquals("Matemática", sheet.getRow(1).getCell(3).getStringCellValue());
            assertEquals("APELLIDOS", sheet.getRow(0).getCell(1).getStringCellValue());
        }
    }

    @Test
    void rejectsGroupsWithoutStudents() {
        when(students.findAll()).thenReturn(List.of(student(1L, "11111111", "Primero", "A")));

        var exception = assertThrows(ResponseStatusException.class,
            () -> controller.studentCsv("Primero", "B"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private static Student student(Long id, String dni, String grade, String section) {
        return Student.builder()
            .id(id).codigo("EST-" + id).dni(dni).nombres("Nombre").apellidos("Apellido")
            .grado(grade).seccion(section).activo(true).build();
    }

    private static Course course(Long id, String code, String name, String grade, String section) {
        return Course.builder()
            .id(id).codigo(code).nombre(name).grado(grade).seccion(section).periodo("2025").build();
    }

    private static Enrollment enrollment(Student student, Course course) {
        return Enrollment.builder().student(student).course(course).activo(true).build();
    }

    private static Competency competency(Long id, Course course, String name) {
        return Competency.builder().id(id).course(course).nombre(name).build();
    }

    private static CompetencyResult result(Student student, Competency competency) {
        return CompetencyResult.builder()
            .student(student).competency(competency).periodo("Bimestre I").nivel("A").conclusion("Logro")
            .build();
    }
}
