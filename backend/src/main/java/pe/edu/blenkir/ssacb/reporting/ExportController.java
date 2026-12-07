package pe.edu.blenkir.ssacb.reporting;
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
import pe.edu.blenkir.ssacb.period.AcademicPeriod;
import pe.edu.blenkir.ssacb.period.AcademicPeriodRepository;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;

@RestController
@RequestMapping("/api/exports")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA')")
public class ExportController {
    private final StudentRepository students;
    private final EnrollmentRepository enrollments;
    private final CompetencyResultRepository results;
    private final AuditService audit;
    private final AcademicPeriodRepository periods;
    private final EvaluationRepository evaluations;

    public record ExportGroup(String grado, String seccion) {}
    public record ExportFilters(String grado,String seccion,Long academicYearId,Long periodId,
                                Long courseId,Boolean enrollmentActive) {}
    public record ValidationIssue(String code,String severity,String message,String studentCode) {}
    public record ValidationReport(boolean ready,int students,int enrollments,int competencyResults,
                                   List<ValidationIssue> errors,List<ValidationIssue> warnings) {}
    private record ExportScope(ExportGroup group,List<Student> students,List<Student> groupStudents,
            Set<Long> studentIds,List<Enrollment> enrollmentRows,List<Enrollment> eligibleEnrollments,
            List<CompetencyResult> competencyRows,Long academicYearId,Long periodId,Long courseId,
            Boolean enrollmentActive) {}

    public ExportController(StudentRepository students,EnrollmentRepository enrollments,
            CompetencyResultRepository results,AuditService audit,AcademicPeriodRepository periods,
            EvaluationRepository evaluations){
        this.students=students;this.enrollments=enrollments;this.results=results;this.audit=audit;
        this.periods=periods;this.evaluations=evaluations;
    }

    private ResponseEntity<byte[]> auditedExport(ResponseEntity<byte[]> response,ExportScope scope,
            String operation,String format,Authentication authentication){
        Map<String,Object> metadata=new HashMap<>();
        metadata.put("formato",format);
        metadata.put("estudiantesEnGrupo",scope.studentIds().size());
        if(scope.academicYearId()!=null)metadata.put("academicYearId",scope.academicYearId());
        if(scope.periodId()!=null)metadata.put("periodId",scope.periodId());
        if(scope.courseId()!=null)metadata.put("courseId",scope.courseId());
        if(scope.enrollmentActive()!=null)metadata.put("enrollmentActive",scope.enrollmentActive());
        audit.logChange(authentication.getName(),operation,"EXPORTACION_SIAGIE",
                scope.group().grado()+"/"+scope.group().seccion(),null,
                metadata,
                null,authentication.getName());
        return response;
    }

    @GetMapping("/siagie/groups") @Transactional(readOnly=true)
    public List<ExportGroup> groups(){
        var groups=students.findDistinctGroups().stream()
            .filter(group->hasText(group.getGrade())&&hasText(group.getSection()))
            .map(group->new ExportGroup(group.getGrade().trim(),group.getSection().trim()))
            .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        groups.sort((first,second)->{
            int gradeOrder=first.grado().compareToIgnoreCase(second.grado());
            return gradeOrder!=0?gradeOrder:first.seccion().compareToIgnoreCase(second.seccion());
        });
        return groups;
    }

    private ExportScope scope(String grado,String seccion,Long academicYearId,Long periodId,
                              Long courseId,Boolean enrollmentActive){
        if(!hasText(grado)||!hasText(seccion)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selecciona un grado y una sección.");
        }
        var group=new ExportGroup(grado.trim(),seccion.trim());
        if(periodId!=null){
            AcademicPeriod selected=periods.findById(periodId)
                    .orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Periodo académico no encontrado."));
            if(academicYearId!=null&&!Objects.equals(selected.getAcademicYear().getId(),academicYearId)){
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"El periodo no pertenece al año escolar seleccionado.");
            }
            if(academicYearId==null)academicYearId=selected.getAcademicYear().getId();
        }
        final Long selectedYearId=academicYearId;
        var groupStudents=students.findByGradoIgnoreCaseAndSeccionIgnoreCase(group.grado(),group.seccion());
        if(groupStudents.isEmpty()){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"No existen estudiantes para el grado y sección seleccionados.");
        }
        var groupStudentIds=groupStudents.stream().map(student->java.util.Objects.requireNonNull(student).getId()).toList();
        var matchingEnrollments=enrollments.findByStudent_IdIn(groupStudentIds).stream()
            .filter(e->selectedYearId==null||e.getCourse().getAcademicYear()!=null
                    &&Objects.equals(e.getCourse().getAcademicYear().getId(),selectedYearId))
            .filter(e->courseId==null||Objects.equals(e.getCourse().getId(),courseId))
            .filter(e->enrollmentActive==null||e.isActivo()==enrollmentActive)
            .filter(e->sameGroup(e.getCourse().getGrado(),e.getCourse().getSeccion(),group))
            .toList();
        boolean enrollmentFilter=academicYearId!=null||courseId!=null||enrollmentActive!=null;
        var studentIds=matchingEnrollments.stream().map(e->e.getStudent().getId())
                .collect(java.util.stream.Collectors.toCollection(HashSet::new));
        if(!enrollmentFilter)studentIds.addAll(groupStudentIds);
        var selectedStudents=groupStudents.stream().filter(s->studentIds.contains(s.getId())).toList();
        var competencyRows=studentIds.isEmpty()?List.<CompetencyResult>of():results.findByStudent_IdIn(new ArrayList<>(studentIds)).stream()
            .filter(r->sameGroup(r.getCompetency().getCourse().getGrado(),r.getCompetency().getCourse().getSeccion(),group))
            .filter(r->selectedYearId==null||r.getCompetency().getCourse().getAcademicYear()!=null
                    &&Objects.equals(r.getCompetency().getCourse().getAcademicYear().getId(),selectedYearId))
            .filter(r->courseId==null||Objects.equals(r.getCompetency().getCourse().getId(),courseId))
            .filter(r->periodId==null||r.getAcademicPeriod()!=null&&Objects.equals(r.getAcademicPeriod().getId(),periodId))
            .toList();
        List<Enrollment> exportedEnrollments=periodId==null?matchingEnrollments:matchingEnrollments.stream()
            .filter(e->evaluations.existsByCourse_IdAndAcademicPeriod_Id(e.getCourse().getId(),periodId)).toList();
        return new ExportScope(group,selectedStudents,groupStudents,studentIds,exportedEnrollments,
                matchingEnrollments,competencyRows,academicYearId,periodId,courseId,enrollmentActive);
    }

    private ExportScope scope(ExportFilters filters){
        return scope(filters.grado(),filters.seccion(),filters.academicYearId(),filters.periodId(),
                filters.courseId(),filters.enrollmentActive());
    }

    @GetMapping("/siagie/validation") @Transactional
    public ValidationReport validateSiagie(@RequestParam String grado,@RequestParam String seccion,
            @RequestParam(required=false) Long academicYearId,@RequestParam(required=false) Long periodId,
            @RequestParam(required=false) Long courseId,@RequestParam(required=false) Boolean enrollmentActive,
            Authentication authentication){
        ExportScope scope=scope(grado,seccion,academicYearId,periodId,courseId,enrollmentActive);
        List<ValidationIssue> errors=new ArrayList<>();
        List<ValidationIssue> warnings=new ArrayList<>();
        for(Student student:scope.groupStudents()){
            if(!hasText(student.getDni())||!student.getDni().matches("\\d{8}")){
                errors.add(new ValidationIssue("INVALID_DNI","ERROR","El DNI debe contener exactamente 8 dígitos.",student.getCodigo()));
            }
            if(!hasText(student.getCodigo())){
                errors.add(new ValidationIssue("MISSING_STUDENT_CODE","ERROR","Falta el código del estudiante.",null));
            }
            if(!hasText(student.getNombres())||!hasText(student.getApellidos())){
                errors.add(new ValidationIssue("MISSING_STUDENT_NAME","ERROR","Faltan nombres o apellidos.",student.getCodigo()));
            }
            if((scope.academicYearId()!=null||scope.courseId()!=null||scope.enrollmentActive()!=null)
                    &&scope.eligibleEnrollments().stream()
                    .noneMatch(enrollment->Objects.equals(enrollment.getStudent().getId(),student.getId()))){
                errors.add(new ValidationIssue("MISSING_ENROLLMENT","ERROR",
                        "No tiene matrícula que coincida con los filtros seleccionados.",student.getCodigo()));
            }
        }
        for(Enrollment enrollment:scope.eligibleEnrollments()){
            Course course=enrollment.getCourse();
            if(!hasText(course.getCodigo())||!hasText(course.getNombre())){
                errors.add(new ValidationIssue("INVALID_COURSE","ERROR","El curso no tiene código o nombre.",enrollment.getStudent().getCodigo()));
            }
            if(scope.periodId()!=null&&!evaluations.existsByCourse_IdAndAcademicPeriod_Id(course.getId(),scope.periodId())){
                warnings.add(new ValidationIssue("NO_PERIOD_EVALUATIONS","WARNING",
                        "El curso no tiene evaluaciones registradas para el periodo seleccionado.",enrollment.getStudent().getCodigo()));
            }
            if(scope.periodId()!=null&&scope.competencyRows().stream().noneMatch(result->
                    Objects.equals(result.getStudent().getId(),enrollment.getStudent().getId())
                            &&Objects.equals(result.getCompetency().getCourse().getId(),course.getId()))){
                warnings.add(new ValidationIssue("NO_COMPETENCY_RESULT","WARNING",
                        "No hay resultados por competencias para el estudiante y curso en el periodo.",enrollment.getStudent().getCodigo()));
            }
        }
        for(CompetencyResult result:scope.competencyRows()){
            if(!List.of("AD","A","B","C").contains(result.getNivel())){
                errors.add(new ValidationIssue("INVALID_COMPETENCY_LEVEL","ERROR",
                        "El nivel de logro debe ser AD, A, B o C.",result.getStudent().getCodigo()));
            }
            if(!hasText(result.getConclusion())){
                warnings.add(new ValidationIssue("MISSING_DESCRIPTIVE_CONCLUSION","WARNING",
                        "El resultado no tiene conclusión descriptiva.",result.getStudent().getCodigo()));
            }
        }
        if(scope.competencyRows().isEmpty()){
            warnings.add(new ValidationIssue("NO_COMPETENCY_RESULTS","WARNING",
                    "No hay resultados por competencias para los filtros seleccionados.",null));
        }
        audit.log(authentication.getName(),"VALIDAR_EXPORTACION_SIAGIE","EXPORTACION_SIAGIE",
                scope.group().grado()+"/"+scope.group().seccion());
        return new ValidationReport(errors.isEmpty(),scope.students().size(),scope.enrollmentRows().size(),
                scope.competencyRows().size(),List.copyOf(errors),List.copyOf(warnings));
    }

    private static boolean hasText(String value){
        return value!=null&&!value.isBlank();
    }

    private static boolean sameGroup(String grado,String seccion,ExportGroup group){
        return grado!=null&&seccion!=null
            &&grado.trim().equals(group.grado())
            &&seccion.trim().equals(group.seccion());
    }

    private static String fileName(String base,ExportGroup group,String extension){
        return base+"_"+filePart(group.grado())+"_"+filePart(group.seccion())+"."+extension;
    }

    private static String filePart(String value){
        String normalized=Normalizer.normalize(value,Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","")
            .replaceAll("[^A-Za-z0-9_-]+","_")
            .replaceAll("^_+|_+$","");
        return normalized.isBlank()?"grupo":normalized;
    }

    private static String csv(Object x){
        String value=x==null?"":String.valueOf(x);
        // Evita que Excel interprete contenido de origen externo como fórmula.
        if(value.matches("(?s)^\\s*[=+@\\-].*"))value="'"+value;
        return "\""+value.replace("\"","\"\"")+"\"";
    }
    private static void row(StringBuilder b,Object... cells){
        for(int i=0;i<cells.length;i++){if(i>0)b.append(',');b.append(csv(cells[i]));}b.append("\r\n");
    }
    private ResponseEntity<byte[]> file(String name,StringBuilder data){
        byte[] bytes=("\uFEFF"+data).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
           .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+name+"\"").body(bytes);
    }
    private ResponseEntity<byte[]> excel(String name,String sheetName,String[] headers,List<Object[]> data){
        try(var workbook=new XSSFWorkbook();var output=new ByteArrayOutputStream()){
            var sheet=workbook.createSheet(sheetName);
            var headerStyle=workbook.createCellStyle();
            var headerFont=workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            var header=sheet.createRow(0);
            for(int i=0;i<headers.length;i++){
                var cell=header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }
            for(int rowIndex=0;rowIndex<data.size();rowIndex++){
                var row=sheet.createRow(rowIndex+1);
                for(int columnIndex=0;columnIndex<headers.length;columnIndex++){
                    var value=data.get(rowIndex)[columnIndex];
                    var cell=row.createCell(columnIndex);
                    if(value instanceof Boolean bool)cell.setCellValue(bool);
                    else if(value instanceof Number number)cell.setCellValue(number.doubleValue());
                    else if(value!=null)cell.setCellValue(String.valueOf(value));
                }
            }
            sheet.createFreezePane(0,1);
            sheet.setAutoFilter(new CellRangeAddress(0,data.size(),0,headers.length-1));
            for(int i=0;i<headers.length;i++)sheet.autoSizeColumn(i);
            workbook.write(output);
            return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+name+"\"")
                .body(output.toByteArray());
        }catch(IOException exception){
            throw new IllegalStateException("No se pudo generar el archivo Excel",exception);
        }
    }

    @GetMapping("/siagie/students.csv") @Transactional
    public ResponseEntity<byte[]> studentCsv(@ModelAttribute ExportFilters filters,Authentication authentication){
        var scope=scope(filters);
        var b=new StringBuilder();row(b,"DNI","CODIGO_ESTUDIANTE","APELLIDOS","NOMBRES","FECHA_NACIMIENTO","GRADO","SECCION","ACTIVO");
        for(var s:scope.students())row(b,s.getDni(),s.getCodigo(),s.getApellidos(),s.getNombres(),s.getFechaNacimiento(),s.getGrado(),s.getSeccion(),s.isActivo());
        return auditedExport(file(fileName("blenkir_padron_siagie_preparacion",scope.group(),"csv"),b),
                scope,"EXPORTAR_PADRON","CSV",authentication);
    }
    public ResponseEntity<byte[]> studentCsv(String grado,String seccion,Authentication authentication){
        return studentCsv(new ExportFilters(grado,seccion,null,null,null,null),authentication);
    }

    @GetMapping("/siagie/enrollments.csv") @Transactional
    public ResponseEntity<byte[]> enrollmentCsv(@ModelAttribute ExportFilters filters,Authentication authentication){
        var scope=scope(filters);
        var b=new StringBuilder();row(b,"DNI","CODIGO_CURSO","CURSO","GRADO","SECCION","PERIODO","MATRICULA_ACTIVA");
        for(var e:scope.enrollmentRows()){
            var s=e.getStudent();var c=e.getCourse();
            row(b,s.getDni(),c.getCodigo(),c.getNombre(),c.getGrado(),c.getSeccion(),c.getPeriodo(),e.isActivo());
        }
        return auditedExport(file(fileName("blenkir_matriculas_siagie_preparacion",scope.group(),"csv"),b),
                scope,"EXPORTAR_MATRICULAS","CSV",authentication);
    }
    public ResponseEntity<byte[]> enrollmentCsv(String grado,String seccion,Authentication authentication){
        return enrollmentCsv(new ExportFilters(grado,seccion,null,null,null,null),authentication);
    }

    @GetMapping("/siagie/competencies.csv") @Transactional
    public ResponseEntity<byte[]> competencyCsv(@ModelAttribute ExportFilters filters,Authentication authentication){
        var scope=scope(filters);
        var b=new StringBuilder();row(b,"DNI","CURSO","COMPETENCIA","PERIODO","NIVEL","CONCLUSION_DESCRIPTIVA");
        for(var r:scope.competencyRows()){
            var s=r.getStudent();var c=r.getCompetency().getCourse();
            row(b,s.getDni(),c.getNombre(),r.getCompetency().getNombre(),r.getPeriodo(),r.getNivel(),r.getConclusion());
        }
        return auditedExport(file(fileName("blenkir_competencias_siagie_preparacion",scope.group(),"csv"),b),
                scope,"EXPORTAR_COMPETENCIAS","CSV",authentication);
    }
    public ResponseEntity<byte[]> competencyCsv(String grado,String seccion,Authentication authentication){
        return competencyCsv(new ExportFilters(grado,seccion,null,null,null,null),authentication);
    }

    @GetMapping("/siagie/students.xlsx") @Transactional
    public ResponseEntity<byte[]> studentExcel(@ModelAttribute ExportFilters filters,Authentication authentication){
        var scope=scope(filters);
        var data=scope.students().stream()
            .map(s->new Object[]{s.getDni(),s.getCodigo(),s.getApellidos(),s.getNombres(),s.getFechaNacimiento(),s.getGrado(),s.getSeccion(),s.isActivo()})
            .toList();
        return auditedExport(excel(fileName("padron_estudiantes",scope.group(),"xlsx"),"Padron",new String[]{"DNI","CODIGO_ESTUDIANTE","APELLIDOS","NOMBRES","FECHA_NACIMIENTO","GRADO","SECCION","ACTIVO"},data),
                scope,"EXPORTAR_PADRON","XLSX",authentication);
    }
    public ResponseEntity<byte[]> studentExcel(String grado,String seccion,Authentication authentication){
        return studentExcel(new ExportFilters(grado,seccion,null,null,null,null),authentication);
    }

    @GetMapping("/siagie/enrollments.xlsx") @Transactional
    public ResponseEntity<byte[]> enrollmentExcel(@ModelAttribute ExportFilters filters,Authentication authentication){
        var scope=scope(filters);
        var data=scope.enrollmentRows().stream()
            .map(e->{var s=e.getStudent();var c=e.getCourse();return new Object[]{s.getDni(),c.getCodigo(),c.getNombre(),c.getGrado(),c.getSeccion(),c.getPeriodo(),e.isActivo()};})
            .toList();
        return auditedExport(excel(fileName("matriculas_por_curso",scope.group(),"xlsx"),"Matriculas",new String[]{"DNI","CODIGO_CURSO","CURSO","GRADO","SECCION","PERIODO","MATRICULA_ACTIVA"},data),
                scope,"EXPORTAR_MATRICULAS","XLSX",authentication);
    }
    public ResponseEntity<byte[]> enrollmentExcel(String grado,String seccion,Authentication authentication){
        return enrollmentExcel(new ExportFilters(grado,seccion,null,null,null,null),authentication);
    }

    @GetMapping("/siagie/competencies.xlsx") @Transactional
    public ResponseEntity<byte[]> competencyExcel(@ModelAttribute ExportFilters filters,Authentication authentication){
        var scope=scope(filters);
        var data=scope.competencyRows().stream()
            .map(r->{var s=r.getStudent();var c=r.getCompetency().getCourse();return new Object[]{s.getDni(),s.getApellidos(),s.getNombres(),c.getNombre(),r.getCompetency().getNombre(),r.getPeriodo(),r.getNivel(),r.getConclusion()};})
            .toList();
        return auditedExport(excel(fileName("logros_por_competencias",scope.group(),"xlsx"),"Logros",new String[]{"DNI","APELLIDOS","NOMBRES","CURSO","COMPETENCIA","PERIODO","NIVEL","CONCLUSION_DESCRIPTIVA"},data),
                scope,"EXPORTAR_COMPETENCIAS","XLSX",authentication);
    }
    public ResponseEntity<byte[]> competencyExcel(String grado,String seccion,Authentication authentication){
        return competencyExcel(new ExportFilters(grado,seccion,null,null,null,null),authentication);
    }
}
