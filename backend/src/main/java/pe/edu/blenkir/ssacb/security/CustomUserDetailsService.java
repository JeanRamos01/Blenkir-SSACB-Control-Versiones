package pe.edu.blenkir.ssacb.security;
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

import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final UserAccountRepository users;
    private final StudentRepository students;
    public CustomUserDetailsService(UserAccountRepository users,StudentRepository students){ this.users=users; this.students=students; }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var u=users.findByUsername(username).orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        boolean studentActive=u.getRole()!=Role.ESTUDIANTE
                || students.findByUser_Username(username)
                        .map(student -> java.util.Objects.requireNonNull(student).isActivo()).orElse(true);
        return User.withUsername(u.getUsername())
                .password(u.getPasswordHash())
                .roles(u.getRole().name())
                .disabled(!u.isActivo()||!studentActive)
                .build();
    }
}
