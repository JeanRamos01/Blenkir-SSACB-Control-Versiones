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

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;

public interface AuditEntryRepository extends JpaRepository<AuditEntry,Long> {
    List<AuditEntry> findTop200ByOrderByFechaDesc();
    @Query("""
        select a from AuditEntry a
        where (:usuario is null or lower(a.usuario) like lower(concat('%',:usuario,'%')))
          and (:entidad is null or lower(a.entidad) like lower(concat('%',:entidad,'%')))
          and (:desde is null or a.fecha>=:desde)
          and (:hasta is null or a.fecha<=:hasta)
        """)
    Page<AuditEntry> search(@Param("usuario") String usuario,@Param("entidad") String entidad,
                           @Param("desde") LocalDateTime desde,@Param("hasta") LocalDateTime hasta,
                           Pageable pageable);
}
