package pe.edu.blenkir.ssacb.config;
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

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Objects;

@Configuration
public class AdminBootstrap {
    @Bean
    @ConditionalOnProperty(name = "app.demo.enabled", havingValue = "false", matchIfMissing = true)
    CommandLineRunner bootstrapAdministrator(UserAccountRepository users,PasswordEncoder encoder,
       @Value("${app.bootstrap.admin-username:admin}") String username,
       @Value("${app.bootstrap.admin-password:}") String password){
        return args -> {
            if(users.count()==0 && password!=null && password.length()>=12){
                var administrator=Objects.requireNonNull(UserAccount.builder().username(username)
                    .passwordHash(encoder.encode(password)).displayName("Administración Blenkir")
                    .role(Role.ADMINISTRADOR).build());
                users.save(administrator);
            }
        };
    }
}
