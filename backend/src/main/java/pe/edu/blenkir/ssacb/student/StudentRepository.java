package pe.edu.blenkir.ssacb.student;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
public interface StudentRepository extends JpaRepository<Student,Long>{
    interface GroupRow {
        String getGrade();
        String getSection();
    }

    Optional<Student> findByDni(String dni);
    Optional<Student> findByCodigo(String codigo);
    Optional<Student> findByUser_Username(String username);
    long countByActivoTrue();
    Page<Student> findByActivo(boolean activo, Pageable pageable);
    Page<Student> findByDniContainingIgnoreCase(String dni, Pageable pageable);
    Page<Student> findByCodigoContainingIgnoreCase(String codigo, Pageable pageable);
    Page<Student> findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCase(String nombres,String apellidos,Pageable pageable);
    List<Student> findByGradoIgnoreCaseAndSeccionIgnoreCase(String grado,String seccion);
    @Query("select s.grado as grade,s.seccion as section from Student s where s.grado is not null and s.seccion is not null group by s.grado,s.seccion")
    List<GroupRow> findDistinctGroups();
}
