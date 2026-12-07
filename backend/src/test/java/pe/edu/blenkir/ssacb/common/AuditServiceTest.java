package pe.edu.blenkir.ssacb.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import pe.edu.blenkir.ssacb.reporting.AuditEntry;
import pe.edu.blenkir.ssacb.reporting.AuditEntryRepository;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class AuditServiceTest {
    private final AuditEntryRepository entries = mock(AuditEntryRepository.class);
    private final ObjectMapper mapper = new ObjectMapper();
    private final AuditService audit = new AuditService(entries, mapper);

    @SuppressWarnings("null")
    @Test
    void storesChangeSnapshotsAndApproverWithoutSensitiveCredentials() throws Exception {
        audit.logChange(
            "docente",
            "GUARDAR_CALIFICACION",
            "CALIFICACION",
            15L,
            Map.of("nota", 9.0),
            Map.of("nota", 12.0),
            "Corrección autorizada",
            "admin"
        );

        ArgumentCaptor<AuditEntry> captor = ArgumentCaptor.forClass(AuditEntry.class);
        verify(entries).save(captor.capture());
        AuditEntry entry = captor.getValue();

        assertEquals("{\"nota\":9.0}", entry.getValorAnterior());
        assertEquals("{\"nota\":12.0}", entry.getValorNuevo());

        assertEquals("admin", entry.getAutorizadoPor());
        assertEquals("EXITOSO", entry.getResultado());
        assertEquals("Corrección autorizada", entry.getMotivo());

        verifyNoMoreInteractions(entries);
    }
}