package fr.lisio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

import fr.lisio.api.SecuriteConfig;

@SpringBootApplication
@Import(SecuriteConfig.class) // sur la classe principale : les tests de tranche web l'appliquent aussi
public class LisioApplication {

	public static void main(String[] args) {
		SpringApplication.run(LisioApplication.class, args);
	}

}
