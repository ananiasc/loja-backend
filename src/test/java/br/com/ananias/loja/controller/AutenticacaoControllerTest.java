package br.com.ananias.loja.controller;

import br.com.ananias.loja.TesteDeController;
import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.dto.TokenResponse;
import br.com.ananias.loja.exception.EmailJaCadastradoException;
import br.com.ananias.loja.repository.ClienteRepository;
import br.com.ananias.loja.service.AutenticacaoService;
import br.com.ananias.loja.service.ClienteService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AutenticacaoController.class, ClienteController.class})
@TesteDeController
class AutenticacaoControllerTest {

    private static final String SENHA = "senha-segura";
    private static final String IP = "127.0.0.1";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder encoder;

    @Autowired
    private ClienteRepository repositorio;

    @MockitoBean
    private AutenticacaoService autenticacao;

    @MockitoBean
    private ClienteService clientes;

    @Test
    void cadastraSemDevolverASenha() throws Exception {
        given(autenticacao.cadastrar("Maria", "Maria@Loja.com", SENHA, IP))
                .willReturn(new ClienteResponse(1L, "Maria", "maria@loja.com"));

        cadastrar("Maria", "Maria@Loja.com", SENHA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("maria@loja.com"))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    void entraEDevolveOToken() throws Exception {
        given(autenticacao.entrar("MARIA@loja.com", SENHA, IP))
                .willReturn(new TokenResponse("token-gerado", "Bearer", Instant.parse("2026-12-15T13:00:00Z")));

        entrar("MARIA@loja.com", SENHA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-gerado"))
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEm").value("2026-12-15T13:00:00Z"));
    }

    @Test
    void consultaOsPropriosDadosComTokenValido() throws Exception {
        given(repositorio.existsByIdAndAtivoTrue(1L)).willReturn(true);
        given(clientes.buscar(1L)).willReturn(new ClienteResponse(1L, "Maria", "maria@loja.com"));

        consultarDados(token(encoder, "loja-backend", Instant.now().plusSeconds(3600)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Maria"));
    }

    @Test
    void recusaEmailRepetido() throws Exception {
        given(autenticacao.cadastrar(any(), any(), any(), any())).willThrow(new EmailJaCadastradoException());

        cadastrar("Outra", "MARIA@loja.com", SENHA)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflito"))
                .andExpect(jsonPath("$.detail").value("E-mail já cadastrado"));
    }

    @Test
    void informaOsCamposInvalidosNoCadastro() throws Exception {
        cadastrar("", "invalido", "curta")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.length()").value(3));

        verifyNoInteractions(autenticacao);
    }

    @Test
    void recusaSenhaAcimaDoLimiteDoBcrypt() throws Exception {
        cadastrar("Maria", "maria@loja.com", "ç".repeat(40))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].mensagem").value("A senha é longa demais"));

        verifyNoInteractions(autenticacao);
    }

    @Test
    void respondeIgualParaSenhaErradaEEmailInexistente() throws Exception {
        given(autenticacao.entrar(any(), any(), any())).willThrow(new BadCredentialsException("inválida"));

        entrar("maria@loja.com", "senha-errada")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
        entrar("ninguem@loja.com", SENHA)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    void exigeTokenNasRotasDoCliente() throws Exception {
        mvc.perform(get("/api/clientes/eu")).andExpect(status().isUnauthorized());

        verifyNoInteractions(clientes);
    }

    @Test
    void recusaTokenDeClienteBloqueadoDepoisDoLogin() throws Exception {
        given(repositorio.existsByIdAndAtivoTrue(1L)).willReturn(false);

        consultarDados(token(encoder, "loja-backend", Instant.now().plusSeconds(3600)))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("invalid_token")));

        verify(repositorio).existsByIdAndAtivoTrue(1L);
        verifyNoInteractions(clientes);
    }

    @Test
    void recusaTokenSemClienteNoSubject() throws Exception {
        consultarDados(token(encoder, "loja-backend", Instant.now().plusSeconds(3600), "maria"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(repositorio, clientes);
    }

    @Test
    void respondeAoLoginDeClienteBloqueadoComoASenhaErrada() throws Exception {
        given(autenticacao.entrar(any(), any(), any())).willThrow(new BadCredentialsException("Cliente bloqueado"));

        entrar("bloqueada@loja.com", SENHA)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Não autorizado"))
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    void recusaTokenExpirado() throws Exception {
        consultarDados(token(encoder, "loja-backend", Instant.now().minusSeconds(3600)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void recusaTokenDeOutroEmissor() throws Exception {
        consultarDados(token(encoder, "outro-emissor", Instant.now().plusSeconds(3600)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void recusaTokenAssinadoComOutraChave() throws Exception {
        JwtEncoder outro = new NimbusJwtEncoder(new ImmutableSecret<>(new byte[32]));

        consultarDados(token(outro, "loja-backend", Instant.now().plusSeconds(3600)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void liberaCorsSomenteParaOFrontend() throws Exception {
        mvc.perform(options("/api/autenticacao/login")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
        mvc.perform(options("/api/autenticacao/login")
                        .header("Origin", "http://outro-site.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    private ResultActions cadastrar(String nome, String email, String senha) throws Exception {
        return mvc.perform(post("/api/autenticacao/cadastro")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nome": "%s", "email": "%s", "senha": "%s"}
                        """.formatted(nome, email, senha)));
    }

    private ResultActions entrar(String email, String senha) throws Exception {
        return mvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "senha": "%s"}
                        """.formatted(email, senha)));
    }

    private ResultActions consultarDados(String token) throws Exception {
        return mvc.perform(get("/api/clientes/eu").header("Authorization", "Bearer " + token));
    }

    private String token(JwtEncoder emissor, String nomeDoEmissor, Instant expiraEm) {
        return token(emissor, nomeDoEmissor, expiraEm, "1");
    }

    private String token(JwtEncoder emissor, String nomeDoEmissor, Instant expiraEm, String cliente) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(nomeDoEmissor)
                .subject(cliente)
                .issuedAt(expiraEm.minusSeconds(3600))
                .expiresAt(expiraEm)
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        return emissor.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
    }
}
