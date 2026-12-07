package pe.edu.blenkir.ssacb.communication;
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
import pe.edu.blenkir.ssacb.student.StudentRepository;
import pe.edu.blenkir.ssacb.guardian.GuardianRepository;
import pe.edu.blenkir.ssacb.guardian.GuardianStudentRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private static final ZoneId LIMA=ZoneId.of("America/Lima");
    private final SchoolNotificationRepository notifications;private final AuditService audit;
    private final NotificationReadReceiptRepository receipts;private final StudentRepository students;
    private final GuardianRepository guardians;private final GuardianStudentRepository guardianStudents;
    private final TeacherRepository teachers;private final CourseRepository courses;
    public NotificationController(SchoolNotificationRepository notifications,AuditService audit,
            NotificationReadReceiptRepository receipts,StudentRepository students,
            GuardianRepository guardians,GuardianStudentRepository guardianStudents,
            TeacherRepository teachers,CourseRepository courses){
        this.notifications=notifications;this.audit=audit;this.receipts=receipts;this.students=students;
        this.guardians=guardians;this.guardianStudents=guardianStudents;
        this.teachers=teachers;this.courses=courses;
    }
    public record SaveNotification(@NotBlank @Size(max=120) String titulo,
            @NotBlank @Size(max=3000) String mensaje,@NotBlank String rolDestino,
            @Size(max=40) String gradoDestino,@Size(max=10) String seccionDestino,
            @NotNull LocalDateTime publicadoDesde,boolean publicado){}
    public record NotificationDto(Long id,String titulo,String mensaje,String rolDestino,LocalDateTime fecha,
            String autor,String gradoDestino,String seccionDestino,LocalDateTime publicadoDesde,
            boolean publicado,boolean leido){}
    private NotificationDto dto(SchoolNotification n,String username){
        boolean read=receipts.findByNotification_IdAndUsername(n.getId(),username).isPresent();
        return new NotificationDto(n.getId(),n.getTitulo(),n.getMensaje(),n.getRolDestino(),n.getFecha(),
                n.getAutor(),n.getGradoDestino(),n.getSeccionDestino(),n.getPublicadoDesde(),
                n.isPublicado(),read);
    }
    @GetMapping @Transactional(readOnly=true)
    public List<NotificationDto> list(Authentication auth){
        String role=auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_","");
        var eligibleStudents=eligibleStudentIds(role,auth.getName());
        return notifications.findAllByOrderByFechaDesc().stream()
           .filter(n->role.equals("ADMINISTRADOR")||!n.isArchivado())
           .filter(n->role.equals("ADMINISTRADOR")||n.isPublicado()&&!n.getPublicadoDesde().isAfter(LocalDateTime.now(LIMA)))
           .filter(n->role.equals("ADMINISTRADOR")||n.getRolDestino().equals("TODOS")||n.getRolDestino().equals(role))
           .filter(n->role.equals("ADMINISTRADOR")||audienceMatches(n,eligibleStudents,role,auth.getName()))
           .map(n->dto(n,auth.getName())).toList();
    }
    @PostMapping @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA')") @Transactional
    public NotificationDto create(@Valid @RequestBody SaveNotification r,Authentication auth){
        if(!r.rolDestino().equals("TODOS") && Arrays.stream(Role.values()).noneMatch(role->role.name().equals(r.rolDestino())))
            throw new IllegalArgumentException("Destinatario inválido");
        validateTarget(r.gradoDestino(),r.seccionDestino());
        var notification=Objects.requireNonNull(SchoolNotification.builder().titulo(r.titulo())
                .mensaje(r.mensaje()).rolDestino(r.rolDestino()).fecha(LocalDateTime.now(LIMA))
                .autor(auth.getName()).gradoDestino(r.gradoDestino()).seccionDestino(r.seccionDestino())
                .publicado(r.publicado()).publicadoDesde(r.publicadoDesde()).build());
        var n=notifications.save(notification);
        audit.log(auth.getName(),"CREAR","COMUNICADO",n.getId());return dto(n,auth.getName());
    }

    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public NotificationDto update(@PathVariable Long id,@Valid @RequestBody SaveNotification r,Authentication auth){
        var notification=notifications.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Comunicado no encontrado"));
        if(!r.rolDestino().equals("TODOS")&&Arrays.stream(Role.values()).noneMatch(role->role.name().equals(r.rolDestino())))
            throw new IllegalArgumentException("Destinatario inválido");
        validateTarget(r.gradoDestino(),r.seccionDestino());
        notification.setTitulo(r.titulo());notification.setMensaje(r.mensaje());notification.setRolDestino(r.rolDestino());
        notification.setGradoDestino(r.gradoDestino());notification.setSeccionDestino(r.seccionDestino());
        notification.setPublicadoDesde(r.publicadoDesde());notification.setPublicado(r.publicado());
        var saved=notifications.save(notification);audit.log(auth.getName(),"ACTUALIZAR","COMUNICADO",id);return dto(saved,auth.getName());
    }

    @PostMapping("/{id}/read") @Transactional
    public NotificationDto markRead(@PathVariable Long id,Authentication auth){
        var notification=notifications.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Comunicado no encontrado."));
        String role=auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_","");
        if(!role.equals("ADMINISTRADOR")&&(!notification.isPublicado()
                ||notification.getPublicadoDesde().isAfter(LocalDateTime.now(LIMA))
                ||!(notification.getRolDestino().equals("TODOS")||notification.getRolDestino().equals(role))
                ||!audienceMatches(notification,eligibleStudentIds(role,auth.getName()),role,auth.getName())))
            throw new org.springframework.security.access.AccessDeniedException("No puede confirmar la lectura de este comunicado.");
        if(receipts.findByNotification_IdAndUsername(id,auth.getName()).isEmpty())
            receipts.save(java.util.Objects.requireNonNull(NotificationReadReceipt.builder().notification(notification)
                    .username(auth.getName()).readAt(LocalDateTime.now(LIMA)).build()));
        audit.log(auth.getName(),"CONFIRMAR_LECTURA","COMUNICADO",id);
        return dto(notification,auth.getName());
    }

    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public void delete(@PathVariable Long id,Authentication auth){
        var notification=notifications.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Comunicado no encontrado"));
        notification.setArchivado(true);notification.setPublicado(false);
        notifications.save(notification);audit.log(auth.getName(),"ARCHIVAR","COMUNICADO",id);
    }

    private Set<Long> eligibleStudentIds(String role,String username){
        if(role.equals("ESTUDIANTE"))return students.findByUser_Username(username)
                .map(student->Set.of(student.getId())).orElse(Set.of());
        if(role.equals("APODERADO")){
            var guardian=guardians.findByUser_Username(username).orElseThrow();
            return guardianStudents.findByGuardian_IdAndAutorizadoTrue(guardian.getId()).stream()
                    .map(link->link.getStudent().getId()).collect(java.util.stream.Collectors.toSet());
        }
        return Set.of();
    }

    private boolean audienceMatches(SchoolNotification notification,Set<Long> studentIds,String role,String username){
        if(notification.getGradoDestino()==null&&notification.getSeccionDestino()==null)return true;
        if(role.equals("SECRETARIA"))return true;
        if(role.equals("DOCENTE")){
            var teacher=teachers.findByUser_Username(username).orElseThrow();
            return courses.findByTeacher_IdAndActivoTrue(teacher.getId()).stream().anyMatch(course->
                    (notification.getGradoDestino()==null||notification.getGradoDestino().equals(course.getGrado()))
                    &&(notification.getSeccionDestino()==null||notification.getSeccionDestino().equals(course.getSeccion())));
        }
        return studentIds.stream().map(studentId->students.findById(java.util.Objects.requireNonNull(studentId)))
                .flatMap(optional->java.util.Objects.requireNonNull(optional).stream()).anyMatch(student->
                (notification.getGradoDestino()==null||notification.getGradoDestino().equals(student.getGrado()))
                &&(notification.getSeccionDestino()==null||notification.getSeccionDestino().equals(student.getSeccion())));
    }

    private void validateTarget(String grade,String section){
        if(section!=null&&(section.isBlank()||grade==null||grade.isBlank()))
            throw new IllegalArgumentException("Para dirigir un comunicado por sección, indique también el grado.");
    }
}
