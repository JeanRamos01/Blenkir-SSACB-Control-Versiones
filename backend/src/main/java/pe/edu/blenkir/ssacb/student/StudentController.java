package pe.edu.blenkir.ssacb.student;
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

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/students")
public class StudentController {
    private final StudentRepository students;
    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final DniUniquenessService dniUniquenessService;
    private final TeacherRepository teachers;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final GuardianStudentRepository guardianStudents;
    private final AuditService audit;

    public StudentController(StudentRepository students, UserAccountRepository users, PasswordEncoder encoder, DniUniquenessService dniUniquenessService,
        TeacherRepository teachers, CourseRepository courses, EnrollmentRepository enrollments,
        GuardianStudentRepository guardianStudents,AuditService audit) {
        this.students = students;
        this.users = users;
        this.encoder = encoder;
        this.dniUniquenessService = dniUniquenessService;
        this.teachers=teachers;this.courses=courses;this.enrollments=enrollments;
        this.guardianStudents=guardianStudents;
        this.audit=audit;
    }

    public record StudentDto(Long id,String codigo,String dni,String nombres,String apellidos,LocalDate fechaNacimiento,String grado,String seccion,String email,String direccion,String telefono,boolean activo,Long version){}
    public record EnrollmentHistoryDto(Long courseId,String course,Integer academicYear,String grade,
            String section,boolean active){}
    public record GuardianSummaryDto(String name,String relationship,String phone,String email){}
    public record StudentHistoryDto(List<EnrollmentHistoryDto> enrollments,
            List<GuardianSummaryDto> guardians){}
    public record SaveStudent(@NotBlank String codigo,@NotBlank @Pattern(regexp = "^\\d{8}$", message = "El DNI debe tener exactamente 8 dígitos numéricos.") String dni,@NotBlank String nombres,@NotBlank String apellidos,LocalDate fechaNacimiento,String grado,String seccion,String email,String direccion,String telefono,String username,String password,Long version){}
    public static StudentDto dto(Student s){return new StudentDto(s.getId(),s.getCodigo(),s.getDni(),s.getNombres(),s.getApellidos(),s.getFechaNacimiento(),s.getGrado(),s.getSeccion(),s.getEmail(),s.getDireccion(),s.getTelefono(),s.isActivo(),s.getVersion());}
    public static StudentDto teacherDto(Student s){return new StudentDto(s.getId(),s.getCodigo(),null,s.getNombres(),s.getApellidos(),null,s.getGrado(),s.getSeccion(),null,null,null,s.isActivo(),s.getVersion());}

    @GetMapping @Transactional @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE','SECRETARIA')")
    public List<StudentDto> all(Authentication auth){
        List<StudentDto> result;
        if(auth.getAuthorities().stream().anyMatch(role->role.getAuthority().equals("ROLE_DOCENTE"))){
            var teacher=teachers.findByUser_Username(auth.getName()).orElseThrow();
            var ids=courses.findByTeacher_IdAndActivoTrue(teacher.getId()).stream()
                .flatMap(course->enrollments.findByCourse_IdAndActivoTrue(course.getId()).stream())
                .map(enrollment->enrollment.getStudent().getId()).collect(java.util.stream.Collectors.toSet());
            result=students.findAllById(Objects.requireNonNull(ids)).stream()
                    .map(StudentController::teacherDto).toList();
        }else{
            result=students.findAll().stream().map(StudentController::dto).toList();
        }
        audit.logChange(auth.getName(),"CONSULTAR_LISTADO","ESTUDIANTES","LISTA",null,
                Map.of("registros",result.size()),null,null);
        return result;
    }

    @GetMapping("/{id}/history")
    @Transactional
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public StudentHistoryDto academicHistory(@PathVariable Long id,Authentication auth){
        var student=students.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado."));
        boolean teacher=auth.getAuthorities().stream()
                .anyMatch(role->role.getAuthority().equals("ROLE_DOCENTE"));
        Set<Long> visibleCourseIds=null;
        if(teacher){
            var currentTeacher=teachers.findByUser_Username(auth.getName())
                    .orElseThrow(()->new IllegalArgumentException("Docente no encontrado."));
            if(!currentTeacher.isActivo())throw new AccessDeniedException("El docente está inactivo.");
            var authorizedCourseIds=courses.findByTeacher_IdAndActivoTrue(currentTeacher.getId()).stream()
                    .map(course->Objects.requireNonNull(course).getId())
                    .collect(java.util.stream.Collectors.toSet());
            boolean hasCurrentEnrollment=enrollments.findByStudent_IdAndActivoTrue(student.getId()).stream()
                    .anyMatch(enrollment->authorizedCourseIds.contains(enrollment.getCourse().getId()));
            if(!hasCurrentEnrollment)
                throw new AccessDeniedException("El estudiante no pertenece a un curso asignado al docente.");
            visibleCourseIds=authorizedCourseIds;
        }
        final Set<Long> teacherCourseIds=visibleCourseIds;
        var enrollmentHistory=enrollments.findByStudent_IdOrderByIdDesc(student.getId()).stream()
                .filter(enrollment->teacherCourseIds==null
                        ||teacherCourseIds.contains(enrollment.getCourse().getId()))
                .map(enrollment->new EnrollmentHistoryDto(enrollment.getCourse().getId(),
                        enrollment.getCourse().getNombre(),
                        enrollment.getCourse().getAcademicYear()==null?null:
                                enrollment.getCourse().getAcademicYear().getYear(),
                        enrollment.getCourse().getGrado(),enrollment.getCourse().getSeccion(),
                        enrollment.isActivo()))
                .toList();
        var guardianHistory=teacher?List.<GuardianSummaryDto>of():
                guardianStudents.findByStudent_IdAndAutorizadoTrue(student.getId()).stream()
                        .map(link->new GuardianSummaryDto(
                                link.getGuardian().getNombres()+" "+link.getGuardian().getApellidos(),
                                link.getParentesco(),link.getGuardian().getTelefono(),
                                link.getGuardian().getEmail()))
                        .toList();
        audit.logChange(auth.getName(),"CONSULTAR_FICHA_INTEGRAL","ESTUDIANTE",student.getId(),null,
                Map.of("matriculas",enrollmentHistory.size(),"apoderados",guardianHistory.size()),null,null);
        return new StudentHistoryDto(enrollmentHistory,guardianHistory);
    }

    @GetMapping("/page")
    @Transactional
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA')")
    public Page<StudentDto> page(@RequestParam(required=false) String q,
                                 @RequestParam(required=false) Boolean active,
                                 @PageableDefault(size=20,sort="id") Pageable pageable,
                                 Authentication authentication) {
        Page<Student> result;
        if(q!=null&&!q.isBlank()) {
            result=students.findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCase(q,q,java.util.Objects.requireNonNull(pageable));
        } else if(active!=null) {
            result=students.findByActivo(active,java.util.Objects.requireNonNull(pageable));
        } else {
            result=students.findAll(java.util.Objects.requireNonNull(pageable));
        }
        var page=result.map(StudentController::dto);
        audit.logChange(authentication.getName(),"CONSULTAR_LISTADO_PAGINADO","ESTUDIANTES","LISTA",null,
                Map.of("registros",page.getNumberOfElements()),null,null);
        return page;
    }

    @PostMapping @Transactional @PreAuthorize("hasRole('ADMINISTRADOR')")
    public StudentDto create(@Valid @RequestBody SaveStudent x){
        String dni = dniUniquenessService.validateAndEnsureAvailable(x.dni());
        if(students.findAll().stream().anyMatch(s->s.getCodigo().equalsIgnoreCase(x.codigo().trim())))
            throw new IllegalArgumentException("El código de estudiante ya existe");
        UserAccount user=null;
        if(x.username()!=null && !x.username().isBlank()){
            if(users.findByUsername(x.username()).isPresent()) throw new IllegalArgumentException("El usuario ya existe");
            var account=Objects.requireNonNull(UserAccount.builder().username(x.username())
                    .passwordHash(encoder.encode(AccountPasswordPolicy.requireInitial(x.password())))
                    .displayName(x.nombres()+" "+x.apellidos()).role(Role.ESTUDIANTE).build());
            user=users.save(account);
        }
        var student=Objects.requireNonNull(Student.builder().codigo(x.codigo()).dni(dni).nombres(x.nombres())
                .apellidos(x.apellidos()).fechaNacimiento(x.fechaNacimiento()).grado(x.grado()).seccion(x.seccion())
                .email(x.email()).direccion(x.direccion()).telefono(x.telefono()).user(user).build());
        return dto(students.save(student));
    }

    @PutMapping("/{id}") @Transactional @PreAuthorize("hasRole('ADMINISTRADOR')")
    public StudentDto update(@PathVariable Long id,@Valid @RequestBody SaveStudent x,Authentication authentication){
        var s=students.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado"));
        if(x.version()==null||!Objects.equals(x.version(),s.getVersion()))
            throw new ConflictException("El estudiante fue modificado desde la última consulta. Actualiza la ficha antes de guardar.");
        String dni = dniUniquenessService.validateAndEnsureAvailable(x.dni(), s.getId(), null, null);
        if(students.findAll().stream().anyMatch(other->!Objects.equals(other.getId(),id)&&other.getCodigo().equalsIgnoreCase(x.codigo().trim())))
            throw new IllegalArgumentException("El código de estudiante ya existe");
        var before=Map.of("codigo",s.getCodigo(),"grado",Objects.toString(s.getGrado(),""),"seccion",Objects.toString(s.getSeccion(),""));
        s.setCodigo(x.codigo().trim());s.setDni(dni);s.setNombres(x.nombres());s.setApellidos(x.apellidos());s.setFechaNacimiento(x.fechaNacimiento());s.setGrado(x.grado());s.setSeccion(x.seccion());s.setEmail(x.email());s.setDireccion(x.direccion());s.setTelefono(x.telefono());
        audit.logChange(authentication.getName(),"ACTUALIZAR","ESTUDIANTE",id,before,
                Map.of("codigo",s.getCodigo(),"grado",Objects.toString(s.getGrado(),""),"seccion",Objects.toString(s.getSeccion(),"")),null,authentication.getName());
        return dto(students.saveAndFlush(s));
    }

    @PatchMapping("/{id}/status") @Transactional @PreAuthorize("hasRole('ADMINISTRADOR')")
    public StudentDto status(@PathVariable Long id,@RequestParam boolean active,@RequestParam Long version,Authentication authentication){
        var student=students.findById(Objects.requireNonNull(id)).orElseThrow();
        if(!Objects.equals(version,student.getVersion()))
            throw new ConflictException("El estudiante fue modificado desde la última consulta. Actualiza la ficha antes de guardar.");
        boolean previous=student.isActivo();
        student.setActivo(active);
        audit.logChange(authentication.getName(),active?"ACTIVAR":"DESACTIVAR","ESTUDIANTE",id,
                Map.of("activo",previous),Map.of("activo",active),null,authentication.getName());
        return dto(students.saveAndFlush(student));
    }
}
