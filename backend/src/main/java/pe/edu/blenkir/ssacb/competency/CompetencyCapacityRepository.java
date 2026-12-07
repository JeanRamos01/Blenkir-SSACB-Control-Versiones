package pe.edu.blenkir.ssacb.competency;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CompetencyCapacityRepository extends JpaRepository<CompetencyCapacity,Long> {
    List<CompetencyCapacity> findByCompetency_IdOrderById(Long competencyId);
    List<CompetencyCapacity> findByCompetency_IdAndActiveTrueOrderById(Long competencyId);
}
