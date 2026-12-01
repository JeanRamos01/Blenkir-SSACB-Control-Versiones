package pe.edu.blenkir.ssacb.common;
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

import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class AuditService {
    private final AuditEntryRepository entries;
    public AuditService(AuditEntryRepository entries){this.entries=entries;}
    public void log(String user,String action,String entity,Object id){
        var entry=Objects.requireNonNull(AuditEntry.builder().fecha(LocalDateTime.now()).usuario(user)
                .accion(action).entidad(entity).referencia(String.valueOf(id)).build());
        entries.save(entry);
    }
    public void logWithReason(String user,String action,String entity,Object id,String reason){
        var entry=Objects.requireNonNull(AuditEntry.builder().fecha(LocalDateTime.now()).usuario(user)
                .accion(action).entidad(entity).referencia(String.valueOf(id)).motivo(reason).build());
        entries.save(entry);
    }
}
