package pe.edu.blenkir.ssacb.period;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AcademicPeriodSnapshotRepository extends JpaRepository<AcademicPeriodSnapshot,Long> {
    List<AcademicPeriodSnapshot> findByAcademicPeriod_IdAndClosureRevisionOrderById(
            Long periodId,Long closureRevision);
}
