package pe.edu.blenkir.ssacb.reporting;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/reports/consolidated")
@Validated
@PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
public class AcademicReportController {
    private static final int EXPORT_LIMIT = 10_000;
    private static final String[] HEADERS = {"DNI", "CODIGO", "APELLIDOS", "NOMBRES", "GRADO",
            "SECCION", "CURSO", "DOCENTE", "MATRICULA_ACTIVA", "PROMEDIO", "ESTADO_EVALUACION",
            "EVALUACIONES", "NOTAS_PENDIENTES", "PESOS_INVALIDOS", "COMPETENCIAS",
            "ASISTENCIAS", "PORCENTAJE_ASISTENCIA"};

    private final AcademicReportService reports;

    public AcademicReportController(AcademicReportService reports) {
        this.reports = reports;
    }

    @GetMapping
    public Page<AcademicReportService.AcademicReportRow> report(
            @RequestParam Long academicYearId,
            @RequestParam(required = false) Long periodId,
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String section,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Boolean enrollmentActive,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int size,
            Authentication authentication) {
        return query(academicYearId, periodId, grade, section, courseId, teacherId, enrollmentActive,
                page, size, authentication);
    }

    @GetMapping("/export.csv")
    public ResponseEntity<byte[]> csv(@RequestParam Long academicYearId,
            @RequestParam(required = false) Long periodId,@RequestParam(required = false) String grade,
            @RequestParam(required = false) String section,@RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long teacherId,@RequestParam(required = false) Boolean enrollmentActive,
            Authentication authentication) {
        Page<AcademicReportService.AcademicReportRow> page = query(academicYearId, periodId, grade,
                section, courseId, teacherId, enrollmentActive, 0, EXPORT_LIMIT, authentication);
        ensureExportWithinLimit(page);
        StringBuilder csv = new StringBuilder();
        appendCsvRow(csv, (Object[]) HEADERS);
        page.getContent().forEach(row -> appendCsvRow(csv, values(row)));
        byte[] content = ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"informe_academico_" + academicYearId + ".csv\"")
                .body(content);
    }

    @GetMapping("/export.xlsx")
    public ResponseEntity<byte[]> excel(@RequestParam Long academicYearId,
            @RequestParam(required = false) Long periodId,@RequestParam(required = false) String grade,
            @RequestParam(required = false) String section,@RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long teacherId,@RequestParam(required = false) Boolean enrollmentActive,
            Authentication authentication) {
        Page<AcademicReportService.AcademicReportRow> page = query(academicYearId, periodId, grade,
                section, courseId, teacherId, enrollmentActive, 0, EXPORT_LIMIT, authentication);
        ensureExportWithinLimit(page);
        try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Informe academico");
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            Row header = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }
            int rowIndex = 1;
            for (var reportRow : page.getContent()) {
                Row excelRow = sheet.createRow(rowIndex++);
                Object[] values = values(reportRow);
                for (int column = 0; column < values.length; column++) {
                    if (values[column] instanceof Number number) {
                        excelRow.createCell(column).setCellValue(number.doubleValue());
                    } else if (values[column] instanceof Boolean bool) {
                        excelRow.createCell(column).setCellValue(bool);
                    } else if (values[column] != null) {
                        excelRow.createCell(column).setCellValue(String.valueOf(values[column]));
                    }
                }
            }
            sheet.createFreezePane(0, 1);
            sheet.setAutoFilter(new CellRangeAddress(0, page.getNumberOfElements(), 0, HEADERS.length - 1));
            for (int i = 0; i < HEADERS.length; i++) sheet.autoSizeColumn(i);
            workbook.write(output);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"informe_academico_" + academicYearId + ".xlsx\"")
                    .body(output.toByteArray());
        } catch (IOException exception) {
            throw new IllegalStateException("No se pudo generar el informe Excel.", exception);
        }
    }

    private Page<AcademicReportService.AcademicReportRow> query(Long yearId, Long periodId, String grade,
            String section, Long courseId, Long teacherId, Boolean enrollmentActive, int page, int size,
            Authentication authentication) {
        boolean teacher = hasRole(authentication, "DOCENTE");
        boolean includeDni = hasRole(authentication, "ADMINISTRADOR");
        return reports.report(yearId, periodId, grade, section, courseId, teacherId, enrollmentActive,
                authentication.getName(), teacher, includeDni, PageRequest.of(page, size));
    }

    private static boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }

    private static void ensureExportWithinLimit(Page<?> page) {
        if (page.getTotalElements() > EXPORT_LIMIT) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "El informe supera el límite de 10 000 filas; aplica filtros adicionales.");
        }
    }

    private static Object[] values(AcademicReportService.AcademicReportRow row) {
        String evaluations = row.evaluations().stream()
                .map(item -> item.name() + "=" + (item.score() == null ? "PENDIENTE" : item.score()))
                .reduce((first, second) -> first + " | " + second).orElse("");
        String competencies = row.competencies().stream()
                .map(item -> item.competency() + "=" + item.level()
                        + (item.conclusion() == null ? "" : ": " + item.conclusion()))
                .reduce((first, second) -> first + " | " + second).orElse("");
        return new Object[]{row.dni(), row.studentCode(), row.lastName(), row.firstName(), row.grade(),
                row.section(), row.courseName(), row.teacherName(), row.enrollmentActive(), row.average(),
                row.evaluationStatus(), evaluations, row.missingGrades(), row.invalidWeights(), competencies,
                row.attendance().total(),
                row.attendance().attendancePercent()};
    }

    private static void appendCsvRow(StringBuilder output, Object[] values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) output.append(',');
            String value = values[i] == null ? "" : String.valueOf(values[i]);
            if (value.matches("(?s)^\\s*[=+@\\-].*")) value = "'" + value;
            output.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        output.append("\r\n");
    }
}
