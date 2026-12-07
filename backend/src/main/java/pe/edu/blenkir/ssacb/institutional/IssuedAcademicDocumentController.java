package pe.edu.blenkir.ssacb.institutional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import pe.edu.blenkir.ssacb.attendance.AttendanceRepository;
import pe.edu.blenkir.ssacb.competency.CompetencyResultRepository;
import pe.edu.blenkir.ssacb.enrollment.EnrollmentRepository;
import pe.edu.blenkir.ssacb.finance.StudentChargeRepository;
import pe.edu.blenkir.ssacb.grade.GradeRepository;
import pe.edu.blenkir.ssacb.student.StudentRepository;
import pe.edu.blenkir.ssacb.common.AuditService;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/academic-documents")
public class IssuedAcademicDocumentController {
    private static final ZoneId LIMA=ZoneId.of("America/Lima");
    private final IssuedAcademicDocumentRepository documents;
    private final StudentRepository students;
    private final EnrollmentRepository enrollments;
    private final GradeRepository grades;
    private final AttendanceRepository attendance;
    private final CompetencyResultRepository competencies;
    private final StudentChargeRepository charges;
    private final SchoolInstitutionConfigRepository institution;
    private final AuditService audit;
    private final ObjectMapper mapper;

    public IssuedAcademicDocumentController(IssuedAcademicDocumentRepository documents,
            StudentRepository students,EnrollmentRepository enrollments,GradeRepository grades,
            AttendanceRepository attendance,CompetencyResultRepository competencies,
            StudentChargeRepository charges,SchoolInstitutionConfigRepository institution,
            AuditService audit,ObjectMapper mapper){
        this.documents=documents;this.students=students;this.enrollments=enrollments;this.grades=grades;
        this.attendance=attendance;this.competencies=competencies;this.charges=charges;
        this.institution=institution;this.audit=audit;this.mapper=mapper;
    }

    public record IssueRequest(@NotNull Long studentId,@NotNull String type){}
    public record DocumentDto(Long id,Long studentId,String student,String type,String code,
            LocalDateTime issuedAt,String issuedBy,String payload,boolean valid){}
    public record PublicVerification(boolean valid,String institution,String type,
            LocalDateTime issuedAt,String notice){}

    @PostMapping @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA')") @Transactional
    public DocumentDto issue(@Valid @RequestBody IssueRequest request,Authentication auth){
        var student=students.findById(Objects.requireNonNull(request.studentId()))
                .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado."));
        IssuedAcademicDocument.Type type;
        try{type=IssuedAcademicDocument.Type.valueOf(request.type().trim().toUpperCase(Locale.ROOT));}
        catch(IllegalArgumentException ex){throw new IllegalArgumentException("Tipo de documento inválido.");}
        var settings=institution.findById(1L)
                .orElseThrow(()->new IllegalStateException("Configure los datos institucionales antes de emitir documentos."));
        var data=new LinkedHashMap<String,Object>();
        data.put("institution",Map.of("name",settings.getInstitutionName(),
                "address",Objects.toString(settings.getAddress(),""),"phone",Objects.toString(settings.getPhone(),""),
                "email",Objects.toString(settings.getEmail(),""),"ruc",Objects.toString(settings.getRuc(),"")));
        data.put("student",Map.of("id",student.getId(),"code",student.getCodigo(),"dni",student.getDni(),
                "names",student.getNombres(),"surnames",student.getApellidos(),
                "grade",Objects.toString(student.getGrado(),""),"section",Objects.toString(student.getSeccion(),""),
                "active",student.isActivo()));
        data.put("issuedAt",LocalDateTime.now(LIMA));
        switch(type){
            case ENROLLMENT,ENROLLMENT_FORM -> data.put("enrollments",
                    enrollments.findByStudent_IdOrderByIdDesc(student.getId()).stream().map(e->Map.of(
                            "course",e.getCourse().getNombre(),"year",e.getCourse().getAcademicYear()==null?"":e.getCourse().getAcademicYear().getYear(),
                            "grade",Objects.toString(e.getCourse().getGrado(),""),"section",Objects.toString(e.getCourse().getSeccion(),""),
                            "active",e.isActivo())).toList());
            case STUDIES,GRADES -> data.put("grades",grades.findByStudent_IdOrderByEvaluation_FechaDesc(student.getId())
                    .stream().map(g->Map.of("course",g.getEvaluation().getCourse().getNombre(),
                            "evaluation",g.getEvaluation().getNombre(),"date",g.getEvaluation().getFecha(),
                            "grade",g.getNota(),"observation",Objects.toString(g.getObservacion(),""))).toList());
            case ACADEMIC_HISTORY -> {
                data.put("enrollments",enrollments.findByStudent_IdOrderByIdDesc(student.getId()).stream()
                        .map(e->Map.of("course",e.getCourse().getNombre(),"year",e.getCourse().getAcademicYear()==null?"":e.getCourse().getAcademicYear().getYear(),"active",e.isActivo())).toList());
                data.put("grades",grades.findByStudent_IdOrderByEvaluation_FechaDesc(student.getId()).stream()
                        .map(g->Map.of("course",g.getEvaluation().getCourse().getNombre(),"evaluation",g.getEvaluation().getNombre(),"grade",g.getNota())).toList());
                data.put("competencies",competencies.findAll().stream()
                        .filter(r->Objects.equals(r.getStudent().getId(),student.getId()))
                        .map(r->Map.of("competency",r.getCompetency().getNombre(),"level",r.getNivel(),
                                "conclusion",Objects.toString(r.getConclusion(),""))).toList());
            }
            case ATTENDANCE -> data.put("attendance",attendance.findByStudent_IdOrderByFechaDesc(student.getId()).stream()
                    .map(a->Map.of("course",a.getCourse().getNombre(),"date",a.getFecha(),"status",a.getEstado().name(),
                            "observation",Objects.toString(a.getObservacion(),""))).toList());
            case ACCOUNT -> {
                var account=charges.findAll().stream().filter(c->Objects.equals(c.getStudent().getId(),student.getId())).toList();
                BigDecimal due=account.stream().map(c->c.getImporte().subtract(c.getPagado()))
                        .reduce(BigDecimal.ZERO,(left,right)->java.util.Objects.requireNonNull(left)
                                .add(java.util.Objects.requireNonNull(right)));
                data.put("charges",account.stream().map(c->Map.of("concept",c.getConcept().getNombre(),
                        "amount",c.getImporte(),"paid",c.getPagado(),"due",c.getImporte().subtract(c.getPagado()),
                        "dueDate",c.getVencimiento())).toList());
                data.put("totalDue",due);
            }
        }
        String code=UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT);
        data.put("verificationCode",code);
        data.put("officialCertificate",false);
        data.put("notice","Documento informativo generado por el sistema; no constituye certificado oficial.");
        String payload;
        try{payload=mapper.writeValueAsString(data);}
        catch(JsonProcessingException ex){throw new IllegalStateException("No se pudo preparar el documento.",ex);}
        var saved=documents.save(Objects.requireNonNull(IssuedAcademicDocument.builder().student(student)
                .type(type).verificationCode(code).issuedAt(LocalDateTime.now(LIMA))
                .issuedBy(auth.getName()).payload(payload).valid(true).build()));
        audit.logChange(auth.getName(),"EMITIR_DOCUMENTO_ACADEMICO","DOCUMENTO_ACADEMICO",saved.getId(),
                null,Map.of("type",type.name(),"studentId",student.getId()),null,auth.getName());
        return dto(saved);
    }

    @GetMapping @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA')") @Transactional(readOnly=true)
    public List<DocumentDto> list(@RequestParam(required=false) Long studentId){
        var source=studentId==null?documents.findAll():documents.findByStudent_IdOrderByIssuedAtDesc(studentId);
        return source.stream().map(IssuedAcademicDocumentController::dto).toList();
    }

    @GetMapping("/verify/{code}") @Transactional(readOnly=true)
    public PublicVerification verify(@PathVariable String code){
        var item=documents.findByVerificationCodeAndValidTrue(code)
                .orElseThrow(()->new IllegalArgumentException("Código no válido o documento anulado."));
        var settings=institution.findById(1L)
                .orElseThrow(()->new IllegalStateException("Configuración institucional no disponible."));
        return new PublicVerification(true,settings.getInstitutionName(),item.getType().name(),
                item.getIssuedAt(),"Documento informativo; no equivale a certificado oficial.");
    }

    private static DocumentDto dto(IssuedAcademicDocument item){
        return new DocumentDto(item.getId(),item.getStudent().getId(),
                item.getStudent().getApellidos()+", "+item.getStudent().getNombres(),
                item.getType().name(),item.getVerificationCode(),item.getIssuedAt(),
                item.getIssuedBy(),item.getPayload(),item.isValid());
    }
}
