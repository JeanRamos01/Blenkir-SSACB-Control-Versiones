package pe.edu.blenkir.ssacb.institutional;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.blenkir.ssacb.common.AuditService;

@RestController
@RequestMapping("/api/institution")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class SchoolInstitutionController {
    private final SchoolInstitutionConfigRepository configs;
    private final AuditService audit;
    public SchoolInstitutionController(SchoolInstitutionConfigRepository configs,AuditService audit){
        this.configs=configs;this.audit=audit;
    }
    public record ConfigInput(@NotBlank @Size(max=160) String institutionName,
            @Size(max=240) String address,@Size(max=40) String phone,@Email @Size(max=120) String email,
            @Pattern(regexp="^$|^\\d{11}$") String ruc,
            @NotNull @Min(1) @Max(20) Integer consecutiveAbsenceThreshold){}

    @GetMapping @Transactional(readOnly=true)
    public SchoolInstitutionConfig get(){
        return configs.findById(1L).orElseThrow(()->new IllegalStateException("Configuración institucional no encontrada."));
    }

    @PutMapping @Transactional
    public SchoolInstitutionConfig update(@Valid @RequestBody ConfigInput request,
            org.springframework.security.core.Authentication auth){
        var config=configs.findById(1L).orElseGet(()->SchoolInstitutionConfig.builder().id(1L).build());
        config.setInstitutionName(request.institutionName().trim());config.setAddress(request.address());
        config.setPhone(request.phone());config.setEmail(request.email());
        config.setRuc(request.ruc()==null||request.ruc().isBlank()?null:request.ruc());
        config.setConsecutiveAbsenceThreshold(request.consecutiveAbsenceThreshold());
        var saved=configs.save(config);
        audit.log(auth.getName(),"ACTUALIZAR_CONFIGURACION_INSTITUCIONAL","CONFIGURACION",1L);
        return saved;
    }
}
