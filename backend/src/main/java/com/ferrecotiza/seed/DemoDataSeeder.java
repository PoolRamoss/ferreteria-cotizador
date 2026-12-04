package com.ferrecotiza.seed;

import com.ferrecotiza.auth.AppUser;
import com.ferrecotiza.auth.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Carga el usuario demo en el primer arranque (solo si APP_SEED_DEMO=true y no hay usuarios). */
@Component
@ConditionalOnProperty(name = "app.seed.demo", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    public DemoDataSeeder(AppUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        users.save(new AppUser("admin@demo.com", encoder.encode("demo1234"), "Administrador Demo"));
        log.info("Usuario demo creado: admin@demo.com");
    }
}
