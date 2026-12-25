package fr.lisio.api;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Sert l'interface Angular, compilée dans static/enseignant lors de la construction de l'image Docker. */
@Configuration(proxyBeanMethods = false)
class InterfaceConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry vues) {
        vues.addRedirectViewController("/enseignant", "/enseignant/");
        vues.addViewController("/enseignant/").setViewName("forward:/enseignant/index.html");
    }
}
