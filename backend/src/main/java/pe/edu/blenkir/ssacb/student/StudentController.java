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

    public StudentController(StudentRepository students, UserAccountRepository users, PasswordEncoder encoder, DniUniquenessService dniUniquenessService,
        TeacherRepository teachers, CourseRepository courses, EnrollmentRepository enrollments) {
        this.students = students;
        this.users = users;
        this.encoder = encoder;
        this.dniUniquenessService = dniUniquenessService;
        this.teachers=teachers;this.courses=courses;this.enrollments=enrollments;
    }

    public record StudentDto(Long id,String codigo,String dni,String nombres,String apellidos,LocalDate fechaNacimiento,String grado,String seccion,String email,String direccion,String telefono,boolean activo){}
    public record SaveStudent(@NotBlank String codigo,@NotBlank @Pattern(regexp = "^\\d{8}$", message = "El DNI debe tener exactamente 8 dígitos numéricos.") String dni,@NotBlank String nombres,@NotBlank String apellidos,LocalDate fechaNacimiento,String grado,String seccion,String email,String direccion,String telefono,String username,String password){}
    public static StudentDto dto(Student s){return new StudentDto(s.getId(),s.getCodigo(),s.getDni(),s.getNombres(),s.getApellidos(),s.getFechaNacimiento(),s.getGrado(),s.getSeccion(),s.getEmail(),s.getDireccion(),s.getTelefono(),s.isActivo());}

    @GetMapping @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE','SECRETARIA')")
    public List<StudentDto> all(Authentication auth){
        if(auth.getAuthorities().stream().anyMatch(role->role.getAuthority().equals("ROLE_DOCENTE"))){
            var teacher=teachers.findByUser_Username(auth.getName()).orElseThrow();
            var ids=courses.findByTeacher_IdAndActivoTrue(teacher.getId()).stream()
                .flatMap(course->enrollments.findByCourse_IdAndActivoTrue(course.getId()).stream())
                .map(enrollment->enrollment.getStudent().getId()).collect(java.util.stream.Collectors.toSet());
            return students.findAllById(Objects.requireNonNull(ids)).stream()
                    .map(StudentController::dto).toList();
        }
        return students.findAll().stream().map(StudentController::dto).toList();
    }

    @GetMapping("/page")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA')")
    public Page<StudentDto> page(@RequestParam(required=false) String q,
                                 @RequestParam(required=false) Boolean active,
                                 @PageableDefault(size=20,sort="id") Pageable pageable) {
        Page<Student> result;
        if(q!=null&&!q.isBlank()) {
            result=students.findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCase(q,q,java.util.Objects.requireNonNull(pageable));
        } else if(active!=null) {
            result=students.findByActivo(active,java.util.Objects.requireNonNull(pageable));
        } else {
            result=students.findAll(java.util.Objects.requireNonNull(pageable));
        }
        return result.map(StudentController::dto);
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
    public StudentDto update(@PathVariable Long id,@Valid @RequestBody SaveStudent x){
        var s=students.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado"));
        String dni = dniUniquenessService.validateAndEnsureAvailable(x.dni(), s.getId(), null, null);
        if(students.findAll().stream().anyMatch(other->!Objects.equals(other.getId(),id)&&other.getCodigo().equalsIgnoreCase(x.codigo().trim())))
            throw new IllegalArgumentException("El código de estudiante ya existe");
        s.setCodigo(x.codigo().trim());s.setDni(dni);s.setNombres(x.nombres());s.setApellidos(x.apellidos());s.setFechaNacimiento(x.fechaNacimiento());s.setGrado(x.grado());s.setSeccion(x.seccion());s.setEmail(x.email());s.setDireccion(x.direccion());s.setTelefono(x.telefono());
        return dto(students.save(s));
    }

    @PatchMapping("/{id}/status") @Transactional @PreAuthorize("hasRole('ADMINISTRADOR')")
    public StudentDto status(@PathVariable Long id,@RequestParam boolean active){
        var student=students.findById(Objects.requireNonNull(id)).orElseThrow();
        student.setActivo(active);
        return dto(students.save(student));
    }
}
