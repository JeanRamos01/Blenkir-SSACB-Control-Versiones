package pe.edu.blenkir.ssacb.course;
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
@Table(name="cursos", uniqueConstraints=@UniqueConstraint(name="uk_curso_year_codigo",columnNames={"academic_year_id","codigo"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Course {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, length=30) private String codigo;
    @Column(nullable=false, length=120) private String nombre;
    @Column(length=40) private String grado;
    @Column(length=10) private String seccion;
    @Column(length=30) private String periodo;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="academic_year_id") private AcademicYear academicYear;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="docente_id") private Teacher teacher;
    @Column(nullable=false) @Builder.Default private boolean activo = true;
    @Column(name="weekly_hours") private Integer weeklyHours;
    @Column(name="is_tutor",nullable=false) @Builder.Default private boolean tutor=false;
}
