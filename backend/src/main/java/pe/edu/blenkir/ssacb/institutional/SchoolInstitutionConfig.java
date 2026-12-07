package pe.edu.blenkir.ssacb.institutional;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name="school_institution_config")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SchoolInstitutionConfig {
    @Id private Long id;
    @Column(name="institution_name",nullable=false,length=160) private String institutionName;
    @Column(length=240) private String address;
    @Column(length=40) private String phone;
    @Column(length=120) private String email;
    @Column(length=11) private String ruc;
    @Column(name="attendance_consecutive_absence_threshold",nullable=false)
    @Builder.Default private Integer consecutiveAbsenceThreshold=3;
}
