package pe.edu.blenkir.ssacb.institutional;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StudentProcedureRepository extends JpaRepository<StudentProcedure,Long> {
    List<StudentProcedure> findByStudent_IdOrderByRequestedAtDesc(Long studentId);
}
