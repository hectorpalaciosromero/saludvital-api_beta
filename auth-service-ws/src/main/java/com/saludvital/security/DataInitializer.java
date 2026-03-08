package com.saludvital.security;

import com.saludvital.Role;
import com.saludvital.User;
import com.saludvital.enums.ERole;
import com.saludvital.repository.RoleRepository;
import com.saludvital.repository.UserRepository;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Inicializa roles y sincroniza un usuario admin para entorno local/clase.
 *
 * Credenciales por defecto:
 * username: admin
 * password: Admin1234!
 *
 * ── Optimización ────────────────────────────────────────────────────────────
 * Solo re-encoda y guarda el admin si el usuario NO existía previamente.
 * BCrypt es intencionalmente costoso (~100ms por encode); ejecutarlo en cada
 * arranque es un desperdicio de CPU y genera una escritura innecesaria en la DB.
 * Si el admin ya existe, se omite el encode y solo se asegura que el rol esté asignado.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_EMAIL    = "admin@saludvital.com";
    private static final String ADMIN_DEFAULT_PASSWORD = "Admin1234!";

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.roleRepository  = roleRepository;
        this.userRepository  = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // 1. Garantizar que todos los roles existen
        crearRolSiNoExiste(ERole.ROLE_ADMIN);
        crearRolSiNoExiste(ERole.ROLE_MEDICO);
        crearRolSiNoExiste(ERole.ROLE_PACIENTE);

        Role adminRole = roleRepository.findByName(ERole.ROLE_ADMIN)
                .orElseThrow(() -> new RuntimeException("Role ADMIN no encontrado"));

        // 2. Crear admin solo si no existe (evita re-encode BCrypt en cada arranque)
        if (userRepository.findByUsername(ADMIN_USERNAME).isEmpty()) {
            User admin = new User(
                    ADMIN_USERNAME,
                    ADMIN_EMAIL,
                    passwordEncoder.encode(ADMIN_DEFAULT_PASSWORD));
            admin.setRoles(Set.of(adminRole));
            userRepository.save(admin);
            log.info("Usuario ADMIN creado: username={}", ADMIN_USERNAME);
        } else {
            log.info("Usuario ADMIN ya existe — sin cambios.");
        }
    }

    private void crearRolSiNoExiste(ERole nombre) {
        if (roleRepository.findByName(nombre).isEmpty()) {
            roleRepository.save(new Role(nombre));
            log.info("Rol creado: {}", nombre.name());
        }
    }
}
