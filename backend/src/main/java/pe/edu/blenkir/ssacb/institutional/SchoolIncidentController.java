package pe.edu.blenkir.ssacb.institutional;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import pe.edu.blenkir.ssacb.common.*;
import pe.edu.blenkir.ssacb.course.*;
import pe.edu.blenkir.ssacb.enrollment.*;
import pe.edu.blenkir.ssacb.staff.*;
import pe.edu.blenkir.ssacb.student.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/school-incidents")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
public class SchoolIncidentController {
    private static final ZoneId LIMA=ZoneId.of("America/Lima");
    private final SchoolIncidentRepository incidents;private final StudentRepository students;
    private final TeacherRepository teachers;private final CourseRepository courses;
    private final EnrollmentRepository enrollments;private final AuditService audit;
    public SchoolIncidentController(SchoolIncidentRepository incidents,StudentRepository students,
            TeacherRepository teachers,CourseRepository courses,EnrollmentRepository enrollments,AuditService audit){
        this.incidents=incidents;this.students=students;this.teachers=teachers;this.courses=courses;
        this.enrollments=enrollments;this.audit=audit;
    }
    public record IncidentInput(@NotNull LocalDateTime occurredAt,@NotBlank @Size(max=200) String place,
            @NotBlank @Size(max=4000) String description,@NotBlank String responsibleUser,
            @Size(max=4000) String actionsTaken,@Size(max=4000) String followUp,
            @NotEmpty List<Long> studentIds){}
    public record IncidentStatus(@NotNull Long version,@NotBlank String status,
            @Size(max=4000) String actionsTaken,@Size(max=4000) String followUp){}
    public record IncidentDto(Long id,LocalDateTime occurredAt,String place,String description,
            String responsibleUser,String actionsTaken,String followUp,String status,
            List<Long> studentIds,Long version){}

    @GetMapping @Transactional(readOnly=true)
    public List<IncidentDto> list(Authentication auth){
        boolean admin=isAdmin(auth);String username=auth.getName();
        return incidents.findAll().stream()
                .filter(item->admin||item.getCreatedBy().equals(username)||item.getResponsibleUser().equals(username))
                .map(SchoolIncidentController::dto).toList();
    }

    @PostMapping @Transactional
    public IncidentDto create(@Valid @RequestBody IncidentInput request,Authentication auth){
        var studentIds=request.studentIds().stream().filter(Objects::nonNull).distinct().toList();
        if(studentIds.size()!=request.studentIds().size())
            throw new IllegalArgumentException("La lista de estudiantes contiene identificadores duplicados o vacíos.");
        var involved=students.findAllById(studentIds).stream().collect(Collectors.toSet());
        if(involved.size()!=studentIds.size())throw new IllegalArgumentException("Uno o más estudiantes no existen.");
        if(!isAdmin(auth)){
            var teacher=teachers.findByUser_Username(auth.getName()).orElseThrow();
            if(!teacher.isActivo())throw new AccessDeniedException("El docente está inactivo.");
            var courseIds=courses.findByTeacher_IdAndActivoTrue(teacher.getId()).stream()
                    .map(course->java.util.Objects.requireNonNull(course).getId()).collect(Collectors.toSet());
            boolean rostered=involved.stream().allMatch(student->enrollments
                    .findByStudent_IdAndActivoTrue(student.getId()).stream()
                    .anyMatch(enrollment->courseIds.contains(enrollment.getCourse().getId())));
            if(!rostered)throw new AccessDeniedException("Solo puede reportar estudiantes de sus cursos asignados.");
        }
        var now=LocalDateTime.now(LIMA);
        var item=incidents.save(Objects.requireNonNull(SchoolIncident.builder()
                .occurredAt(request.occurredAt()).place(request.place().trim())
                .description(request.description().trim()).responsibleUser(request.responsibleUser().trim())
                .actionsTaken(request.actionsTaken()).followUp(request.followUp())
                .createdBy(auth.getName()).createdAt(now).updatedAt(now).students(involved).build()));
        audit.logChange(auth.getName(),"REGISTRAR_INCIDENCIA_CONVIVENCIA","CASO_CONVIVENCIA",item.getId(),
                null,Map.of("estudiantes",studentIds.size(),"estado",item.getStatus().name()),null,null);
        return dto(item);
    }

    @PatchMapping("/{id}/status") @Transactional
    public IncidentDto update(@PathVariable Long id,@Valid @RequestBody IncidentStatus request,
            Authentication auth){
        var item=incidents.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Caso no encontrado."));
        if(!isAdmin(auth)&&!item.getResponsibleUser().equals(auth.getName())
                &&!item.getCreatedBy().equals(auth.getName()))
            throw new AccessDeniedException("No está autorizado para consultar o actualizar este caso.");
        if(!Objects.equals(item.getVersion(),request.version()))
            throw new ConflictException("El caso cambió desde su consulta. Actualice antes de guardar.");
        SchoolIncident.Status status;
        try{status=SchoolIncident.Status.valueOf(request.status().trim().toUpperCase(Locale.ROOT));}
        catch(IllegalArgumentException ex){throw new IllegalArgumentException("Estado de caso inválido.");}
        var before=item.getStatus();item.setStatus(status);item.setActionsTaken(request.actionsTaken());
        item.setFollowUp(request.followUp());item.setUpdatedAt(LocalDateTime.now(LIMA));
        var saved=incidents.saveAndFlush(item);
        audit.logChange(auth.getName(),"ACTUALIZAR_CASO_CONVIVENCIA","CASO_CONVIVENCIA",id,
                Map.of("estado",before.name()),Map.of("estado",status.name()),null,auth.getName());
        return dto(saved);
    }

    private boolean isAdmin(Authentication auth){
        return auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMINISTRADOR"));
    }
    private static IncidentDto dto(SchoolIncident item){
        return new IncidentDto(item.getId(),item.getOccurredAt(),item.getPlace(),item.getDescription(),
                item.getResponsibleUser(),item.getActionsTaken(),item.getFollowUp(),item.getStatus().name(),
                item.getStudents().stream().map(student->java.util.Objects.requireNonNull(student).getId()).toList(),item.getVersion());
    }
}
