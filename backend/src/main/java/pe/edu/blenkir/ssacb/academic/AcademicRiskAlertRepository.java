package pe.edu.blenkir.ssacb.academic;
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
import java.util.Collection;
import java.util.List;

public interface AcademicRiskAlertRepository extends JpaRepository<AcademicRiskAlert, Long> {
    boolean existsByStudent_IdAndCourse_IdAndPeriodoAndEstadoNot(
            Long studentId, Long courseId, String periodo, String estado);
    List<AcademicRiskAlert> findAllByOrderByFechaGeneracionDesc();
    List<AcademicRiskAlert> findByCourse_Teacher_IdOrderByFechaGeneracionDesc(Long teacherId);
    List<AcademicRiskAlert> findByStudent_IdInOrderByFechaGeneracionDesc(Collection<Long> studentIds);
    List<AcademicRiskAlert> findByStudent_IdOrderByFechaGeneracionDesc(Long studentId);
}
