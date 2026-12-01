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

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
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

    public record ExportGroup(String grado, String seccion) {}
    private record ExportScope(ExportGroup group, List<Student> students, Set<Long> studentIds) {}

    public ExportController(StudentRepository students,EnrollmentRepository enrollments,CompetencyResultRepository results){
        this.students=students;this.enrollments=enrollments;this.results=results;
    }

    @GetMapping("/siagie/groups") @Transactional(readOnly=true)
    public List<ExportGroup> groups(){
        var groups=students.findAll().stream()
            .filter(s->hasText(s.getGrado())&&hasText(s.getSeccion()))
            .map(s->new ExportGroup(s.getGrado().trim(),s.getSeccion().trim()))
            .distinct()
            .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        groups.sort((first,second)->{
            int gradeOrder=first.grado().compareToIgnoreCase(second.grado());
            return gradeOrder!=0?gradeOrder:first.seccion().compareToIgnoreCase(second.seccion());
        });
        return groups;
    }

    private ExportScope scope(String grado,String seccion){
        if(!hasText(grado)||!hasText(seccion)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selecciona un grado y una sección.");
        }
        var group=new ExportGroup(grado.trim(),seccion.trim());
        var groupStudents=students.findAll().stream()
            .filter(s->sameGroup(s.getGrado(),s.getSeccion(),group))
            .toList();
        if(groupStudents.isEmpty()){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"No existen estudiantes para el grado y sección seleccionados.");
        }
        var studentIds=new HashSet<Long>();
        for(var student:groupStudents)studentIds.add(student.getId());
        return new ExportScope(group,groupStudents,studentIds);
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

    @GetMapping("/siagie/students.csv") @Transactional(readOnly=true)
    public ResponseEntity<byte[]> studentCsv(@RequestParam String grado,@RequestParam String seccion){
        var scope=scope(grado,seccion);
        var b=new StringBuilder();row(b,"DNI","CODIGO_ESTUDIANTE","APELLIDOS","NOMBRES","FECHA_NACIMIENTO","GRADO","SECCION","ACTIVO");
        for(var s:scope.students())row(b,s.getDni(),s.getCodigo(),s.getApellidos(),s.getNombres(),s.getFechaNacimiento(),s.getGrado(),s.getSeccion(),s.isActivo());
        return file(fileName("blenkir_padron_siagie_preparacion",scope.group(),"csv"),b);
    }

    @GetMapping("/siagie/enrollments.csv") @Transactional(readOnly=true)
    public ResponseEntity<byte[]> enrollmentCsv(@RequestParam String grado,@RequestParam String seccion){
        var scope=scope(grado,seccion);
        var b=new StringBuilder();row(b,"DNI","CODIGO_CURSO","CURSO","GRADO","SECCION","PERIODO","MATRICULA_ACTIVA");
        for(var e:enrollments.findAll()){
            var s=e.getStudent();var c=e.getCourse();
            if(scope.studentIds().contains(s.getId())&&sameGroup(c.getGrado(),c.getSeccion(),scope.group())){
                row(b,s.getDni(),c.getCodigo(),c.getNombre(),c.getGrado(),c.getSeccion(),c.getPeriodo(),e.isActivo());
            }
        }
        return file(fileName("blenkir_matriculas_siagie_preparacion",scope.group(),"csv"),b);
    }

    @GetMapping("/siagie/competencies.csv") @Transactional(readOnly=true)
    public ResponseEntity<byte[]> competencyCsv(@RequestParam String grado,@RequestParam String seccion){
        var scope=scope(grado,seccion);
        var b=new StringBuilder();row(b,"DNI","CURSO","COMPETENCIA","PERIODO","NIVEL","CONCLUSION_DESCRIPTIVA");
        for(var r:results.findAll()){
            var s=r.getStudent();var c=r.getCompetency().getCourse();
            if(scope.studentIds().contains(s.getId())&&sameGroup(c.getGrado(),c.getSeccion(),scope.group())){
                row(b,s.getDni(),c.getNombre(),r.getCompetency().getNombre(),r.getPeriodo(),r.getNivel(),r.getConclusion());
            }
        }
        return file(fileName("blenkir_competencias_siagie_preparacion",scope.group(),"csv"),b);
    }

    @GetMapping("/siagie/students.xlsx") @Transactional(readOnly=true)
    public ResponseEntity<byte[]> studentExcel(@RequestParam String grado,@RequestParam String seccion){
        var scope=scope(grado,seccion);
        var data=scope.students().stream()
            .map(s->new Object[]{s.getDni(),s.getCodigo(),s.getApellidos(),s.getNombres(),s.getFechaNacimiento(),s.getGrado(),s.getSeccion(),s.isActivo()})
            .toList();
        return excel(fileName("padron_estudiantes",scope.group(),"xlsx"),"Padron",new String[]{"DNI","CODIGO_ESTUDIANTE","APELLIDOS","NOMBRES","FECHA_NACIMIENTO","GRADO","SECCION","ACTIVO"},data);
    }

    @GetMapping("/siagie/enrollments.xlsx") @Transactional(readOnly=true)
    public ResponseEntity<byte[]> enrollmentExcel(@RequestParam String grado,@RequestParam String seccion){
        var scope=scope(grado,seccion);
        var data=enrollments.findAll().stream()
            .filter(e->scope.studentIds().contains(e.getStudent().getId())
                &&sameGroup(e.getCourse().getGrado(),e.getCourse().getSeccion(),scope.group()))
            .map(e->{var s=e.getStudent();var c=e.getCourse();return new Object[]{s.getDni(),c.getCodigo(),c.getNombre(),c.getGrado(),c.getSeccion(),c.getPeriodo(),e.isActivo()};})
            .toList();
        return excel(fileName("matriculas_por_curso",scope.group(),"xlsx"),"Matriculas",new String[]{"DNI","CODIGO_CURSO","CURSO","GRADO","SECCION","PERIODO","MATRICULA_ACTIVA"},data);
    }

    @GetMapping("/siagie/competencies.xlsx") @Transactional(readOnly=true)
    public ResponseEntity<byte[]> competencyExcel(@RequestParam String grado,@RequestParam String seccion){
        var scope=scope(grado,seccion);
        var data=results.findAll().stream()
            .filter(r->scope.studentIds().contains(r.getStudent().getId())
                &&sameGroup(r.getCompetency().getCourse().getGrado(),r.getCompetency().getCourse().getSeccion(),scope.group()))
            .map(r->{var s=r.getStudent();var c=r.getCompetency().getCourse();return new Object[]{s.getDni(),s.getApellidos(),s.getNombres(),c.getNombre(),r.getCompetency().getNombre(),r.getPeriodo(),r.getNivel(),r.getConclusion()};})
            .toList();
        return excel(fileName("logros_por_competencias",scope.group(),"xlsx"),"Logros",new String[]{"DNI","APELLIDOS","NOMBRES","CURSO","COMPETENCIA","PERIODO","NIVEL","CONCLUSION_DESCRIPTIVA"},data);
    }
}
