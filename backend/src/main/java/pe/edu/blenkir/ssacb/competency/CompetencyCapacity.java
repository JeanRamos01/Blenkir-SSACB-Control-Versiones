package pe.edu.blenkir.ssacb.competency;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name="competency_capacities",
       uniqueConstraints=@UniqueConstraint(name="uk_competency_capacity",columnNames={"competency_id","name"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CompetencyCapacity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional=false,fetch=FetchType.LAZY)
    @JoinColumn(name="competency_id",nullable=false)
    private Competency competency;

    @Column(nullable=false,length=200)
    private String name;

    @Column(length=1000)
    private String description;

    @Column(nullable=false)
    @Builder.Default
    private boolean active=true;
}
