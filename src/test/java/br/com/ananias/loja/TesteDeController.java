package br.com.ananias.loja;

import br.com.ananias.loja.config.CorsProperties;
import br.com.ananias.loja.config.JwtConfig;
import br.com.ananias.loja.config.JwtProperties;
import br.com.ananias.loja.config.SegurancaConfig;
import br.com.ananias.loja.repository.ClienteRepository;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ActiveProfiles("test")
@Import({SegurancaConfig.class, JwtConfig.class})
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
@MockitoBean(types = {UserDetailsService.class, ClienteRepository.class})
public @interface TesteDeController {
}
