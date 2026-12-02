package fr.lisio;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base de données des tests : un PostgreSQL jetable, même version qu'en développement, démarré dans Docker.
 * @ServiceConnection donne automatiquement son adresse, son utilisateur et son mot de passe à Spring :
 * les tests n'ont plus besoin de la base locale ni du fichier .env (ils tournent aussi en CI).
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"));
    }
}
