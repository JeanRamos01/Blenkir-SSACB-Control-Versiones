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
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Objects;

@Service
public class AuditService {
    private static final ZoneId LIMA=ZoneId.of("America/Lima");
    private final AuditEntryRepository entries;
    private final ObjectMapper objectMapper;
    public AuditService(AuditEntryRepository entries,ObjectMapper objectMapper){
        this.entries=entries;
        this.objectMapper=objectMapper;
    }
    public void log(String user,String action,String entity,Object id){
        logChange(user,action,entity,id,null,null,null,null);
    }
    public void logWithReason(String user,String action,String entity,Object id,String reason){
        logChange(user,action,entity,id,null,null,reason,null);
    }
    public void logChange(String user,String action,String entity,Object id,
            Map<String,?> before,Map<String,?> after,String reason,String authorizedBy){
        var entry=Objects.requireNonNull(AuditEntry.builder().fecha(LocalDateTime.now(LIMA)).usuario(user)
                .accion(action).entidad(entity).referencia(String.valueOf(id)).motivo(reason)
                .valorAnterior(serialize(before)).valorNuevo(serialize(after))
                .autorizadoPor(authorizedBy).resultado("EXITOSO").build());
        entries.save(entry);
    }
    private String serialize(Map<String,?> snapshot){
        if(snapshot==null)return null;
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar el cambio para la auditoría.",e);
        }
    }
}
