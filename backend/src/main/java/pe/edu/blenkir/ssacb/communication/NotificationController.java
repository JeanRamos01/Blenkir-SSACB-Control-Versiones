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

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final SchoolNotificationRepository notifications;private final AuditService audit;
    public NotificationController(SchoolNotificationRepository notifications,AuditService audit){this.notifications=notifications;this.audit=audit;}
    public record SaveNotification(@NotBlank @Size(max=120) String titulo,@NotBlank @Size(max=3000) String mensaje,@NotBlank String rolDestino){}
    public record NotificationDto(Long id,String titulo,String mensaje,String rolDestino,LocalDateTime fecha,String autor){}
    static NotificationDto dto(SchoolNotification n){return new NotificationDto(n.getId(),n.getTitulo(),n.getMensaje(),n.getRolDestino(),n.getFecha(),n.getAutor());}
    @GetMapping @Transactional(readOnly=true)
    public List<NotificationDto> list(Authentication auth){
        String role=auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_","");
        return notifications.findAllByOrderByFechaDesc().stream()
           .filter(n->role.equals("ADMINISTRADOR")||n.getRolDestino().equals("TODOS")||n.getRolDestino().equals(role))
           .map(NotificationController::dto).toList();
    }
    @PostMapping @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA')") @Transactional
    public NotificationDto create(@Valid @RequestBody SaveNotification r,Authentication auth){
        if(!r.rolDestino().equals("TODOS") && Arrays.stream(Role.values()).noneMatch(role->role.name().equals(r.rolDestino())))
            throw new IllegalArgumentException("Destinatario inválido");
        var notification=Objects.requireNonNull(SchoolNotification.builder().titulo(r.titulo())
                .mensaje(r.mensaje()).rolDestino(r.rolDestino()).fecha(LocalDateTime.now())
                .autor(auth.getName()).build());
        var n=notifications.save(notification);
        audit.log(auth.getName(),"CREAR","COMUNICADO",n.getId());return dto(n);
    }

    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public NotificationDto update(@PathVariable Long id,@Valid @RequestBody SaveNotification r,Authentication auth){
        var notification=notifications.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Comunicado no encontrado"));
        if(!r.rolDestino().equals("TODOS")&&Arrays.stream(Role.values()).noneMatch(role->role.name().equals(r.rolDestino())))
            throw new IllegalArgumentException("Destinatario inválido");
        notification.setTitulo(r.titulo());notification.setMensaje(r.mensaje());notification.setRolDestino(r.rolDestino());
        var saved=notifications.save(notification);audit.log(auth.getName(),"ACTUALIZAR","COMUNICADO",id);return dto(saved);
    }

    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public void delete(@PathVariable Long id,Authentication auth){
        if(!notifications.existsById(Objects.requireNonNull(id)))
            throw new IllegalArgumentException("Comunicado no encontrado");
        notifications.deleteById(id);audit.log(auth.getName(),"ELIMINAR","COMUNICADO",id);
    }
}
