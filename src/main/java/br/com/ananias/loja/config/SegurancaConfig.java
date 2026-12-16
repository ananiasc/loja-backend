package br.com.ananias.loja.config;

import br.com.ananias.loja.repository.ClienteRepository;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.time.Clock;
import java.util.List;

@Configuration
public class SegurancaConfig {

    static final int CUSTO_BCRYPT = 12;

    private static final String POLITICA_DE_CONTEUDO = "default-src 'none'; frame-ancestors 'none'";
    private static final String[] LEITURA_PUBLICA = {
            "/api/categorias",
            "/api/produtos",
            "/api/produtos/*",
            "/api/secoes",
            "/api/secoes/*/produtos",
            "/api/estilos",
            "/api/avaliacoes",
            "/api/institucional",
            "/imagens/**"
    };

    @Bean
    SecurityFilterChain filtros(
            HttpSecurity http, @Qualifier("handlerExceptionResolver") HandlerExceptionResolver erros,
            ClienteRepository clientes) {
        FiltroDeTamanhoDoCorpo filtroDeTamanho = new FiltroDeTamanhoDoCorpo(
                PathPatternRequestMatcher.withDefaults().matcher("/api/autenticacao/**"), erros);
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .headers(cabecalhos -> cabecalhos
                        .referrerPolicy(referencia -> referencia.policy(ReferrerPolicy.NO_REFERRER))
                        .contentSecurityPolicy(conteudo -> conteudo.policyDirectives(POLITICA_DE_CONTEUDO)))
                .addFilterAfter(filtroDeTamanho, CorsFilter.class)
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requisicoes -> requisicoes
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/autenticacao/cadastro", "/api/autenticacao/login")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, LEITURA_PUBLICA).permitAll()
                        .requestMatchers(HttpMethod.HEAD, LEITURA_PUBLICA).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(servidor -> servidor.jwt(jwt -> jwt
                        .jwtAuthenticationConverter(new ConversorDoTokenDeCliente(clientes))))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(CorsProperties propriedades) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(propriedades.origens());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        cors.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        cors.setExposedHeaders(List.of(HttpHeaders.RETRY_AFTER));

        UrlBasedCorsConfigurationSource origem = new UrlBasedCorsConfigurationSource();
        origem.registerCorsConfiguration("/api/**", cors);
        return origem;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(CUSTO_BCRYPT);
    }

    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService usuarios, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provedor = new DaoAuthenticationProvider(usuarios);
        provedor.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provedor);
    }
}
