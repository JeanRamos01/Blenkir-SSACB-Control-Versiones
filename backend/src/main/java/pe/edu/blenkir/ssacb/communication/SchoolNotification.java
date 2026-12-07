package pe.edu.blenkir.ssacb.communication;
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
@Table(name="comunicados_blenkir")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SchoolNotification {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=120) private String titulo;
    @Column(nullable=false,length=3000) private String mensaje;
    @Column(nullable=false,length=30) private String rolDestino;
    @Column(nullable=false) private LocalDateTime fecha;
    @Column(nullable=false,length=80) private String autor;
    @Column(name="grado_destino",length=40) private String gradoDestino;
    @Column(name="seccion_destino",length=10) private String seccionDestino;
    @Column(nullable=false) @Builder.Default private boolean publicado=true;
    @Column(name="publicado_desde",nullable=false) private LocalDateTime publicadoDesde;
    @Column(nullable=false) @Builder.Default private boolean archivado=false;
}
