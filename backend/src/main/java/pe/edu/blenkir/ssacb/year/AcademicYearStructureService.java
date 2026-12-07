package pe.edu.blenkir.ssacb.year;

import pe.edu.blenkir.ssacb.common.AuditService;
import pe.edu.blenkir.ssacb.competency.*;
import pe.edu.blenkir.ssacb.course.*;
import pe.edu.blenkir.ssacb.period.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class AcademicYearStructureService {
    private final AcademicYearRepository years;
    private final AcademicPeriodRepository periods;
    private final CourseRepository courses;
    private final CompetencyRepository competencies;
    private final CompetencyCapacityRepository capacities;
    private final AuditService audit;

    public AcademicYearStructureService(AcademicYearRepository years,AcademicPeriodRepository periods,
            CourseRepository courses,CompetencyRepository competencies,
            CompetencyCapacityRepository capacities,AuditService audit) {
        this.years=years;
        this.periods=periods;
        this.courses=courses;
        this.competencies=competencies;
        this.capacities=capacities;
        this.audit=audit;
    }

    public record CopyResult(int courses,int competencies,int capacities) {}

    @Transactional
    public CopyResult copyStructure(Long sourceYearId,Long targetYearId,boolean copyTeacherAssignments,
                                    String username) {
        if(Objects.equals(sourceYearId,targetYearId))
            throw new IllegalArgumentException("El año de origen y destino deben ser distintos.");
        var source=years.findById(Objects.requireNonNull(sourceYearId))
                .orElseThrow(()->new IllegalArgumentException("Año de origen no encontrado."));
        var target=years.findById(Objects.requireNonNull(targetYearId))
                .orElseThrow(()->new IllegalArgumentException("Año de destino no encontrado."));
        if(target.getStatus()!=AcademicYear.Status.PLANNING)
            throw new IllegalArgumentException("Solo se puede copiar la estructura a un año en planificación.");
        if(!courses.findByAcademicYear_Id(targetYearId).isEmpty())
            throw new IllegalArgumentException("El año destino ya tiene cursos; no se modificó su configuración.");

        var sourcePeriods=periods.findByAcademicYear_IdOrderByNumberAsc(sourceYearId);
        var targetPeriods=periods.findByAcademicYear_IdOrderByNumberAsc(targetYearId);
        var targetByNumber=new HashMap<Integer,AcademicPeriod>();
        targetPeriods.forEach(period->targetByNumber.put(period.getNumber(),period));
        sourcePeriods.forEach(period->{
            var targetPeriod=targetByNumber.get(period.getNumber());
            if(targetPeriod!=null)targetPeriod.setName(period.getName());
        });

        int copiedCourses=0,copiedCompetencies=0,copiedCapacities=0;
        for(var sourceCourse:courses.findByAcademicYear_IdAndActivoTrue(sourceYearId)) {
            var targetCourse=Objects.requireNonNull(Course.builder()
                    .codigo(sourceCourse.getCodigo())
                    .nombre(sourceCourse.getNombre())
                    .grado(sourceCourse.getGrado())
                    .seccion(sourceCourse.getSeccion())
                    .periodo(null)
                    .academicYear(target)
                    .teacher(copyTeacherAssignments?sourceCourse.getTeacher():null)
                    .activo(true)
                    .build());
            targetCourse=Objects.requireNonNull(courses.save(targetCourse));
            copiedCourses++;
            for(var sourceCompetency:competencies.findByCourse_IdAndActivoTrue(sourceCourse.getId())) {
                var targetCompetency=Objects.requireNonNull(Competency.builder()
                        .course(targetCourse)
                        .nombre(sourceCompetency.getNombre())
                        .descripcion(sourceCompetency.getDescripcion())
                        .activo(true)
                        .build());
                targetCompetency=Objects.requireNonNull(competencies.save(targetCompetency));
                copiedCompetencies++;
                for(var sourceCapacity:capacities.findByCompetency_IdAndActiveTrueOrderById(sourceCompetency.getId())) {
                    capacities.save(Objects.requireNonNull(CompetencyCapacity.builder()
                            .competency(targetCompetency)
                            .name(sourceCapacity.getName())
                            .description(sourceCapacity.getDescription())
                            .active(true)
                            .build()));
                    copiedCapacities++;
                }
            }
        }
        audit.logChange(username,"COPIAR_ESTRUCTURA_ANUAL","AÑO_ESCOLAR",targetYearId,
                Map.of("añoOrigen",source.getYear()),
                Map.of("cursos",copiedCourses,"competencias",copiedCompetencies,"capacidades",copiedCapacities,
                        "asignacionesDocenteCopiadas",copyTeacherAssignments),null,username);
        return new CopyResult(copiedCourses,copiedCompetencies,copiedCapacities);
    }
}
