package pe.edu.blenkir.ssacb.institutional;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IssuedAcademicDocumentRepository extends JpaRepository<IssuedAcademicDocument,Long> {
    List<IssuedAcademicDocument> findByStudent_IdOrderByIssuedAtDesc(Long studentId);
    Optional<IssuedAcademicDocument> findByVerificationCodeAndValidTrue(String code);
    long countByValidTrue();
}
