package pe.edu.blenkir.ssacb.competency;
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

@Entity
@Table(name="logros_competencias_blenkir",uniqueConstraints=@UniqueConstraint(columnNames={"competencia_id","estudiante_id","periodo"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CompetencyResult {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="competencia_id") private Competency competency;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="estudiante_id") private Student student;
    @Column(nullable=false,length=30) private String periodo;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="academic_period_id") private AcademicPeriod academicPeriod;
    @Column(nullable=false,length=2) private String nivel;
    @Column(length=1000) private String conclusion;
    @Column(length=2000) private String fortalezas;
    @Column(length=2000) private String dificultades;
    @Column(length=2000) private String aspectosMejora;
    @Column(length=2000) private String sugerencias;
    @Column(length=2000) private String recomendaciones;
    @Column(length=4000) private String evidencias;
    @Column(length=1000) private String avance;
    @Version private Long version;
}
