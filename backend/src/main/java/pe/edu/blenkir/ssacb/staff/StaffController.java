package pe.edu.blenkir.ssacb.staff;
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
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/staff")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class StaffController {
    private final SchoolStaffRepository staff;
    private final AuditService audit;
    public StaffController(SchoolStaffRepository staff,AuditService audit){this.staff=staff;this.audit=audit;}

    public record StaffRequest(@NotBlank @Pattern(regexp="\\d{8}") String dni,
       @NotBlank String nombreCompleto,@NotBlank String cargo,String correo,String telefono,boolean activo){}
    public record StaffDto(Long id,String dni,String nombreCompleto,String cargo,String correo,String telefono,boolean activo){}
    static StaffDto dto(SchoolStaff s){return new StaffDto(s.getId(),s.getDni(),s.getNombreCompleto(),s.getCargo(),s.getCorreo(),s.getTelefono(),s.isActivo());}

    @GetMapping @Transactional(readOnly=true)
    public List<StaffDto> list(){return staff.findAll().stream().map(StaffController::dto).toList();}

    @PostMapping @Transactional
    public StaffDto create(@Valid @RequestBody StaffRequest r,Authentication a){
        if(staff.findAll().stream().anyMatch(s->s.getDni().equals(r.dni())))
            throw new IllegalArgumentException("El DNI ya está registrado en personal");
        var newStaff=Objects.requireNonNull(SchoolStaff.builder().dni(r.dni()).nombreCompleto(r.nombreCompleto())
           .cargo(r.cargo()).correo(r.correo()).telefono(r.telefono()).activo(true).build());
        var s=staff.save(newStaff);
        audit.log(a.getName(),"CREAR","PERSONAL",s.getId());return dto(s);
    }

    @PutMapping("/{id}") @Transactional
    public StaffDto update(@PathVariable Long id,@Valid @RequestBody StaffRequest r,Authentication a){
        var s=staff.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Personal no encontrado"));
        if(staff.findAll().stream().anyMatch(other->!Objects.equals(other.getId(),id)&&other.getDni().equals(r.dni())))
            throw new IllegalArgumentException("El DNI ya está registrado en personal");
        s.setDni(r.dni());s.setNombreCompleto(r.nombreCompleto());s.setCargo(r.cargo());
        s.setCorreo(r.correo());s.setTelefono(r.telefono());s.setActivo(r.activo());
        audit.log(a.getName(),"ACTUALIZAR","PERSONAL",id);return dto(staff.save(s));
    }

    @PatchMapping("/{id}/status") @Transactional
    public StaffDto status(@PathVariable Long id,@RequestParam boolean active,Authentication a){
        var s=staff.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Personal no encontrado"));
        s.setActivo(active);
        audit.log(a.getName(),active?"ACTIVAR":"DESACTIVAR","PERSONAL",id);
        return dto(staff.save(s));
    }
}
