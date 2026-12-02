package fr.lisio;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Toute l'application démarre, sur un PostgreSQL jetable : Flyway applique V1 et V2, Hibernate valide les entités. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class LisioApplicationTests {

    @Test
    void contextLoads() {
    }
}
