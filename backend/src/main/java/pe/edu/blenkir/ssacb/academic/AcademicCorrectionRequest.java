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

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "academic_correction_requests")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AcademicCorrectionRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "record_type", nullable = false, length = 20)
    private RecordType recordType;

    @Column(name = "record_id", nullable = false)
    private Long recordId;

    @Column(name = "requested_by", nullable = false, length = 80)
    private String requestedBy;

    @Column(nullable = false, length = 2000)
    private String reason;

    @Column(name = "previous_value", length = 100)
    private String previousValue;

    @Column(name = "proposed_value", nullable = false, length = 100)
    private String proposedValue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Status status = Status.PENDING;

    @Column(name = "reviewed_by", length = 80)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "admin_response", length = 2000)
    private String adminResponse;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public enum RecordType { NUMERIC, COMPETENCY }
    public enum Status { PENDING, APPROVED, REJECTED }
}
