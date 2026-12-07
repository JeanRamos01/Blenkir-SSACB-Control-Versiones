package pe.edu.blenkir.ssacb.common;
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

import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class DniUniquenessService {
    private final StudentRepository students;
    private final TeacherRepository teachers;
    private final GuardianRepository guardians;

    public DniUniquenessService(StudentRepository students, TeacherRepository teachers, GuardianRepository guardians) {
        this.students = students;
        this.teachers = teachers;
        this.guardians = guardians;
    }

    public String validateAndEnsureAvailable(String dni) {
        return validateAndEnsureAvailable(dni, null, null, null);
    }

    public String validateAndEnsureAvailable(String dni, Long ignoreStudentId, Long ignoreTeacherId, Long ignoreGuardianId) {
        String normalizedDni = DniValidator.requireValid(dni);

        if (students.findByDni(normalizedDni)
                .filter(student -> !Objects.equals(student.getId(), ignoreStudentId))
                .isPresent()) {
            throw new IllegalArgumentException("El DNI ya está registrado por un estudiante.");
        }

        if (teachers.findByDni(normalizedDni)
                .filter(teacher -> !Objects.equals(teacher.getId(), ignoreTeacherId))
                .isPresent()) {
            throw new IllegalArgumentException("El DNI ya está registrado por un docente.");
        }

        if (guardians.findByDni(normalizedDni)
                .filter(guardian -> !Objects.equals(guardian.getId(), ignoreGuardianId))
                .isPresent()) {
            throw new IllegalArgumentException("El DNI ya está registrado por un apoderado.");
        }

        return normalizedDni;
    }
}
