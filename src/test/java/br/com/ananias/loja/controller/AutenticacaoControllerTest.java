package br.com.ananias.loja.controller;

import br.com.ananias.loja.TesteDeIntegracao;
import br.com.ananias.loja.model.Cliente;
import br.com.ananias.loja.repository.ClienteRepository;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TesteDeIntegracao
class AutenticacaoControllerTest {

    private static final String SENHA = "senha-segura";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ClienteRepository clientes;

    @Autowired
    private JwtEncoder encoder;

    @BeforeEach
    void limpar() {
        clientes.deleteAll();
    }

    @Test
    void cadastraEntraEConsultaOsPropriosDados() throws Exception {
        cadastrar("Maria", "Maria@Loja.com", SENHA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("maria@loja.com"))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());

        String resposta = entrar("MARIA@loja.com", SENHA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEm").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        consultarDados(JsonPath.read(resposta, "$.token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Maria"));
    }

    @Test
    void guardaSomenteOHashDaSenha() throws Exception {
        cadastrar("Maria", "maria@loja.com", SENHA).andExpect(status().isCreated());

        Cliente salvo = clientes.findByEmail("maria@loja.com").orElseThrow();
        assertThat(salvo.getSenhaHash()).startsWith("$2").doesNotContain(SENHA);
    }

    @Test
    void recusaEmailRepetido() throws Exception {
        cadastrar("Maria", "maria@loja.com", SENHA).andExpect(status().isCreated());

        cadastrar("Outra", "MARIA@loja.com", SENHA)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("E-mail já cadastrado"));
    }

    @Test
    void informaOsCamposInvalidosNoCadastro() throws Exception {
        cadastrar("", "invalido", "curta")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.length()").value(3));
    }

    @Test
    void recusaSenhaAcimaDoLimiteDoBcrypt() throws Exception {
        cadastrar("Maria", "maria@loja.com", "ç".repeat(40)).andExpect(status().isBadRequest());
    }

    @Test
    void respondeIgualParaSenhaErradaEEmailInexistente() throws Exception {
        cadastrar("Maria", "maria@loja.com", SENHA).andExpect(status().isCreated());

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
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(nomeDoEmissor)
                .subject("1")
                .issuedAt(expiraEm.minusSeconds(3600))
                .expiresAt(expiraEm)
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        return emissor.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
    }
}
