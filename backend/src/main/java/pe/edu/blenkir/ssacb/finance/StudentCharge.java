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
import java.time.LocalDate;

@Entity
@Table(name="cuentas_por_cobrar",uniqueConstraints=@UniqueConstraint(columnNames={"estudiante_id","concepto_id","periodo"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StudentCharge {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="estudiante_id") private Student student;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="concepto_id") private PaymentConcept concept;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal importe;
    @Column(nullable=false,precision=12,scale=2) @Builder.Default private BigDecimal pagado=BigDecimal.ZERO;
    @Column(nullable=false) private LocalDate vencimiento;
    @Column(nullable=false,length=50) private String periodo;
    @Version private Long version;
}
