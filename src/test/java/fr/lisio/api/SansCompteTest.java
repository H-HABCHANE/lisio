package fr.lisio.api;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

class SansCompteTest {

    @Test
    void sansMotDePasseConfigureLeCompteEnseignantNExistePas() {
        var config = new SecuriteConfig();
        var comptes = config.comptes(config.encodeur(), "");
        assertThatThrownBy(() -> comptes.loadUserByUsername("enseignant")).isInstanceOf(UsernameNotFoundException.class);
    }
}
