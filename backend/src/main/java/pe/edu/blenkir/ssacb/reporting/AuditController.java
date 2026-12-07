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

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class AuditController {
    private final AuditEntryRepository entries;
    public AuditController(AuditEntryRepository entries){this.entries=entries;}
    @GetMapping
    public List<AuditEntry> list(){return entries.findTop200ByOrderByFechaDesc();}
    @GetMapping("/page")
    public Page<AuditEntry> page(@RequestParam(required=false) String usuario,
                                 @RequestParam(required=false) String entidad,
                                 @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate desde,
                                 @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate hasta,
                                 @PageableDefault(size=20,sort="fecha") Pageable pageable){
        LocalDateTime start=desde==null?null:desde.atStartOfDay();
        LocalDateTime end=hasta==null?null:hasta.plusDays(1).atStartOfDay();
        return entries.search(usuario,entidad,start,end,java.util.Objects.requireNonNull(pageable));
    }
}
