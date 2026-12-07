package pe.edu.blenkir.ssacb.finance;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name="pagos_blenkir")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StudentPayment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="cuenta_id") private StudentCharge charge;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal importe;
    @Column(nullable=false,length=30) private String medio;
    @Column(nullable=false) private LocalDateTime fecha;
    @Column(nullable=false,length=80) private String registradoPor;
    @Column(length=100) private String referencia;
    @Column(name="clave_idempotencia",length=80,unique=true) private String idempotencyKey;
    @Column(nullable=false) @Builder.Default private boolean reversed = false;
    @Column(name="reversed_at") private java.time.LocalDateTime reversedAt;
    @Column(name="reversed_by",length=80) private String reversedBy;
    @Column(name="reversal_reason",length=1000) private String reversalReason;
}
