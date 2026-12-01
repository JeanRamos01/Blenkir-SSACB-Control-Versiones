package pe.edu.blenkir.ssacb;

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
