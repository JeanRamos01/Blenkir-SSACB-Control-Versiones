package pe.edu.blenkir.ssacb.institutional;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import pe.edu.blenkir.ssacb.common.AuditService;
import pe.edu.blenkir.ssacb.enrollment.EnrollmentRepository;
import pe.edu.blenkir.ssacb.student.StudentRepository;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/student-procedures")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA')")
public class StudentProcedureController {
    private static final ZoneId LIMA=ZoneId.of("America/Lima");
    private final StudentProcedureRepository procedures;
    private final StudentRepository students;
    private final EnrollmentRepository enrollments;
    private final AuditService audit;

    public StudentProcedureController(StudentProcedureRepository procedures,StudentRepository students,
            EnrollmentRepository enrollments,AuditService audit){
        this.procedures=procedures;this.students=students;this.enrollments=enrollments;this.audit=audit;
    }

    public record ProcedureInput(@NotNull Long studentId,@NotBlank String type,
            @NotNull LocalDate requestedAt,@NotBlank @Size(max=2000) String reason,
            @Size(max=200) String destinationInstitution,@NotBlank String responsibleUser,
            @Size(max=500) String documentReference){}
    public record StatusInput(@NotBlank String status,@Size(max=500) String documentReference){}
    public record ProcedureDto(Long id,Long studentId,String student,String type,LocalDate requestedAt,
            LocalDate completedAt,String reason,String destinationInstitution,String status,
            String responsibleUser,String documentReference,String createdBy){}

    @GetMapping @Transactional(readOnly=true)
    public List<ProcedureDto> list(@RequestParam(required=false) Long studentId){
        var source=studentId==null?procedures.findAll():procedures.findByStudent_IdOrderByRequestedAtDesc(studentId);
        return source.stream().map(StudentProcedureController::dto).toList();
    }

    @PostMapping @Transactional
    public ProcedureDto create(@Valid @RequestBody ProcedureInput request,Authentication auth){
        StudentProcedure.Type type;
        try{type=StudentProcedure.Type.valueOf(request.type().trim().toUpperCase(Locale.ROOT));}
        catch(IllegalArgumentException ex){throw new IllegalArgumentException("Tipo de trámite inválido.");}
        var student=students.findById(Objects.requireNonNull(request.studentId()))
                .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado."));
        if(!student.isActivo())throw new IllegalArgumentException("El estudiante ya está inactivo.");
        if(type==StudentProcedure.Type.TRANSFER&&(request.destinationInstitution()==null
                ||request.destinationInstitution().isBlank()))
            throw new IllegalArgumentException("Indique la institución de destino para un traslado.");
        var item=procedures.save(Objects.requireNonNull(StudentProcedure.builder().student(student)
                .type(type).requestedAt(request.requestedAt()).reason(request.reason().trim())
                .destinationInstitution(request.destinationInstitution())
                .responsibleUser(request.responsibleUser().trim())
                .documentReference(request.documentReference()).createdBy(auth.getName())
                .createdAt(LocalDateTime.now(LIMA)).build()));
        audit.logChange(auth.getName(),"CREAR_TRAMITE_ESTUDIANTE","TRAMITE_ESTUDIANTE",item.getId(),
                null,Map.of("tipo",type.name(),"estudianteId",student.getId()),item.getReason(),null);
        return dto(item);
    }

    @PatchMapping("/{id}/status") @Transactional
    public ProcedureDto updateStatus(@PathVariable Long id,@Valid @RequestBody StatusInput request,
            Authentication auth){
        var item=procedures.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Trámite no encontrado."));
        StudentProcedure.Status target;
        try{target=StudentProcedure.Status.valueOf(request.status().trim().toUpperCase(Locale.ROOT));}
        catch(IllegalArgumentException ex){throw new IllegalArgumentException("Estado de trámite inválido.");}
        var current=item.getStatus();
        boolean validTransition=(current==StudentProcedure.Status.REQUESTED
                &&(target==StudentProcedure.Status.IN_REVIEW||target==StudentProcedure.Status.REJECTED))
                ||(current==StudentProcedure.Status.IN_REVIEW
                &&(target==StudentProcedure.Status.APPROVED||target==StudentProcedure.Status.REJECTED))
                ||(current==StudentProcedure.Status.APPROVED&&target==StudentProcedure.Status.COMPLETED);
        if(!validTransition)throw new IllegalArgumentException("Transición de trámite no permitida.");
        if(target==StudentProcedure.Status.COMPLETED){
            item.getStudent().setActivo(false);
            enrollments.findByStudent_IdAndActivoTrue(item.getStudent().getId())
                    .forEach(enrollment->enrollment.setActivo(false));
            item.setCompletedAt(LocalDate.now(LIMA));
        }
        item.setStatus(target);
        if(request.documentReference()!=null)item.setDocumentReference(request.documentReference());
        var saved=procedures.saveAndFlush(item);
        audit.logChange(auth.getName(),"CAMBIAR_ESTADO_TRAMITE_ESTUDIANTE","TRAMITE_ESTUDIANTE",id,
                Map.of("estado",current.name()),Map.of("estado",target.name()),item.getReason(),auth.getName());
        return dto(saved);
    }

    private static ProcedureDto dto(StudentProcedure item){
        var student=item.getStudent();
        return new ProcedureDto(item.getId(),student.getId(),student.getApellidos()+", "+student.getNombres(),
                item.getType().name(),item.getRequestedAt(),item.getCompletedAt(),item.getReason(),
                item.getDestinationInstitution(),item.getStatus().name(),item.getResponsibleUser(),
                item.getDocumentReference(),item.getCreatedBy());
    }
}
