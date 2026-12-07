package pe.edu.blenkir.ssacb.reporting;

import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.blenkir.ssacb.common.AuditService;
import pe.edu.blenkir.ssacb.competency.Competency;
import pe.edu.blenkir.ssacb.competency.CompetencyResult;
import pe.edu.blenkir.ssacb.competency.CompetencyResultRepository;
import pe.edu.blenkir.ssacb.course.Course;
import pe.edu.blenkir.ssacb.evaluation.EvaluationRepository;
import pe.edu.blenkir.ssacb.enrollment.Enrollment;
import pe.edu.blenkir.ssacb.enrollment.EnrollmentRepository;
import pe.edu.blenkir.ssacb.period.AcademicPeriodRepository;
import pe.edu.blenkir.ssacb.year.AcademicYear;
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
    private final AuditService audit=mock(AuditService.class);
    private final AcademicPeriodRepository periods=mock(AcademicPeriodRepository.class);
    private final EvaluationRepository evaluations=mock(EvaluationRepository.class);
    private final ExportController controller = new ExportController(students, enrollments, results,audit,periods,evaluations);
    private final UsernamePasswordAuthenticationToken auth=new UsernamePasswordAuthenticationToken("secretaria",null);

    @Test
    void groupsAreUniqueAndSorted() {
        when(students.findDistinctGroups()).thenReturn(List.of(
            group("Segundo","B"),group("Primero","A")
        ));

        assertEquals(List.of(
            new ExportController.ExportGroup("Primero", "A"),
            new ExportController.ExportGroup("Segundo", "B")
        ), controller.groups());
    }

    @Test
    void studentExcelContainsOnlyTheSelectedGroup() throws Exception {
        when(students.findByGradoIgnoreCaseAndSeccionIgnoreCase("Primero","A")).thenReturn(List.of(
            student(1L, "11111111", "Primero", "A")
        ));

        var response = controller.studentExcel("Primero", "A",auth);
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
        var matchingCourse = course(10L, "MAT-A", "Matemática", "Primero", "A");
        var otherSectionCourse = course(11L, "MAT-B", "Matemática", "Primero", "B");
        when(students.findByGradoIgnoreCaseAndSeccionIgnoreCase("Primero","A")).thenReturn(List.of(target));
        when(enrollments.findByStudent_IdIn(List.of(1L))).thenReturn(List.of(
            enrollment(target, matchingCourse),
            enrollment(target, otherSectionCourse)
        ));

        var response = controller.enrollmentCsv("Primero", "A",auth);
        var csv = new String(response.getBody(), StandardCharsets.UTF_8);

        assertEquals(2, csv.lines().count());
        org.junit.jupiter.api.Assertions.assertTrue(csv.contains("\"11111111\",\"MAT-A\",\"Matemática\""));
        org.junit.jupiter.api.Assertions.assertFalse(csv.contains("22222222"));
        org.junit.jupiter.api.Assertions.assertFalse(csv.contains("MAT-B"));
    }

    @Test
    void competencyExcelExcludesResultsOutsideTheSelectedGroup() throws Exception {
        var target = student(1L, "11111111", "Primero", "A");
        var matchingCourse = course(10L, "MAT-A", "Matemática", "Primero", "A");
        var otherSectionCourse = course(11L, "MAT-B", "Matemática", "Primero", "B");
        var matchingCompetency = competency(20L, matchingCourse, "Resuelve problemas");
        var otherCompetency = competency(21L, otherSectionCourse, "Resuelve problemas");
        when(students.findByGradoIgnoreCaseAndSeccionIgnoreCase("Primero","A")).thenReturn(List.of(target));
        when(results.findByStudent_IdIn(List.of(1L))).thenReturn(List.of(
            result(target, matchingCompetency),
            result(target, otherCompetency)
        ));

        var response = controller.competencyExcel("Primero", "A",auth);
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
        when(students.findByGradoIgnoreCaseAndSeccionIgnoreCase("Primero","B")).thenReturn(List.of());

        var exception = assertThrows(ResponseStatusException.class,
            () -> controller.studentCsv("Primero", "B",auth));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void siagieValidationFlagsInvalidIdentityBeforeExport() {
        var student=student(1L,"123","Primero","A");
        when(students.findByGradoIgnoreCaseAndSeccionIgnoreCase("Primero","A")).thenReturn(List.of(student));

        var validation=controller.validateSiagie("Primero","A",null,null,null,null,auth);

        org.junit.jupiter.api.Assertions.assertFalse(validation.ready());
        org.junit.jupiter.api.Assertions.assertEquals("INVALID_DNI",validation.errors().get(0).code());
    }

    @Test
    void enrollmentExportAppliesYearCourseAndEnrollmentStatusFilters() {
        var student=student(1L,"11111111","Primero","A");
        var year=AcademicYear.builder().id(2026L).year(2026).build();
        var course=course(10L,"MAT-A","Matemática","Primero","A");
        course.setAcademicYear(year);
        var active=enrollment(student,course);
        var inactive=Enrollment.builder().student(student).course(course).activo(false).build();
        when(students.findByGradoIgnoreCaseAndSeccionIgnoreCase("Primero","A")).thenReturn(List.of(student));
        when(enrollments.findByStudent_IdIn(List.of(1L))).thenReturn(List.of(active,inactive));

        var response=controller.enrollmentCsv(new ExportController.ExportFilters(
                "Primero","A",2026L,null,10L,true),auth);
        var csv=new String(response.getBody(),StandardCharsets.UTF_8);

        assertEquals(2,csv.lines().count());
        org.junit.jupiter.api.Assertions.assertTrue(csv.contains("\"MAT-A\""));
        org.junit.jupiter.api.Assertions.assertTrue(csv.contains("\"true\""));
        org.junit.jupiter.api.Assertions.assertFalse(csv.contains("\"false\""));
    }

    private static Student student(Long id, String dni, String grade, String section) {
        return Student.builder()
            .id(id).codigo("EST-" + id).dni(dni).nombres("Nombre").apellidos("Apellido")
            .grado(grade).seccion(section).activo(true).build();
    }

    private static StudentRepository.GroupRow group(String grade,String section){
        return new StudentRepository.GroupRow(){
            public String getGrade(){return grade;}
            public String getSection(){return section;}
        };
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
