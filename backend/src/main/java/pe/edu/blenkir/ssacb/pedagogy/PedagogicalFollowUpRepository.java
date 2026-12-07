package pe.edu.blenkir.ssacb.pedagogy;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PedagogicalFollowUpRepository extends JpaRepository<PedagogicalFollowUp,Long> {
    List<PedagogicalFollowUp> findByStudent_IdOrderByIdentifiedAtDesc(Long studentId);
}
