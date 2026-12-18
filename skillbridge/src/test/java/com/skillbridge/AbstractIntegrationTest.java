package com.skillbridge;

import com.skillbridge.entity.Role;
import com.skillbridge.entity.User;
import com.skillbridge.repository.UserRepository;
import com.skillbridge.security.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.UUID;

@SpringBootTest
@AutoConfigureMockMvc
// Valeurs de TEST uniquement (jamais de vrais secrets ici)
@TestPropertySource(properties = {
        "app.jwt.secret=une-cle-de-test-assez-longue-pour-hs256-1234567890",
        "app.admin.email=admin-test@skillbridge.local",
        "app.admin.password=AdminTest!2026"
})
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();   // arrêté automatiquement à la fin des tests
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected JwtService jwtService;

    /** Crée un utilisateur de test (email unique) avec le rôle demandé. */
    protected User createUser(Role role) {
        User user = new User();
        user.setFirstName("Test");
        user.setLastName(role.name());
        user.setEmail(role.name().toLowerCase() + "-" + UUID.randomUUID() + "@test.local");
        // on ne se connecte pas par mot de passe dans ces tests
        user.setPassword("empreinte-bidon");
        user.setRole(role);
        user.setEnabled(true);
        return userRepository.save(user);
    }

    /** Crée un utilisateur et renvoie l'en-tête "Authorization" prêt à l'emploi. */
    protected String bearerFor(Role role) {
        User user = createUser(role);
        return "Bearer " + jwtService.generateToken(user.getEmail(), role.name());
    }
}