package pe.edu.blenkir.ssacb.identity;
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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager auth;
    private final UserAccountRepository users;
    private final StudentRepository students;
    private final JwtService jwt;
    public AuthController(AuthenticationManager auth,UserAccountRepository users,StudentRepository students,JwtService jwt){this.auth=auth;this.users=users;this.students=students;this.jwt=jwt;}

    record LoginRequest(@NotBlank String username,@NotBlank String password){}
    record AuthResponse(String token,String username,String displayName,String role){}

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest req){
        var user=users.findByUsername(req.username());
        if(user.isPresent()){
            var account=user.get();
            boolean inactiveStudent=account.isActivo()&&account.getRole()==Role.ESTUDIANTE
                    && students.findByUser_Username(req.username())
                        .map(student->!student.isActivo()).orElse(false);
            if(!account.isActivo()||inactiveStudent){
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("message","Tu usuario está inactivo."));
            }
        }
        auth.authenticate(new UsernamePasswordAuthenticationToken(req.username(),req.password()));
        var u=user.orElseThrow();
        return ResponseEntity.ok(new AuthResponse(jwt.generate(u),u.getUsername(),u.getDisplayName(),u.getRole().name()));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication a){
        var u=users.findByUsername(a.getName()).orElseThrow();
        return ResponseEntity.ok(Map.of("username",u.getUsername(),"displayName",u.getDisplayName(),"role",u.getRole().name()));
    }
}
