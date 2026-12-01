package pe.edu.blenkir.ssacb.evaluation;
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
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface EvaluationRepository extends JpaRepository<Evaluation,Long>{
    List<Evaluation> findByCourse_IdOrderByFechaDesc(Long courseId);
    List<Evaluation> findByCourse_Teacher_IdOrderByFechaDesc(Long teacherId);
    @Query("select coalesce(sum(e.peso),0) from Evaluation e where e.course.id=:courseId and e.academicPeriod.id=:periodId and (:excludeId is null or e.id<>:excludeId)")
    Integer sumPesoByCourseAndPeriod(@Param("courseId") Long courseId,@Param("periodId") Long periodId,@Param("excludeId") Long excludeId);
}
