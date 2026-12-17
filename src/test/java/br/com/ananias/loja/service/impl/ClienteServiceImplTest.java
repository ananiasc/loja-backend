package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.exception.EmailJaCadastradoException;
import br.com.ananias.loja.model.Cliente;
import br.com.ananias.loja.repository.ClienteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServiceImplTest {

    @Mock
    private ClienteRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private ClienteServiceImpl service;

    @Test
    void cadastraComEmailNormalizadoESenhaCodificada() {
        when(passwordEncoder.encode("senha-segura")).thenReturn("hash");
        when(repository.saveAndFlush(any())).thenAnswer(chamada -> chamada.getArgument(0));

        service.cadastrar(" Maria ", " Maria@Loja.COM ", "senha-segura");

        ArgumentCaptor<Cliente> salvo = ArgumentCaptor.forClass(Cliente.class);
        verify(repository).saveAndFlush(salvo.capture());
        assertThat(salvo.getValue().getNome()).isEqualTo("Maria");
        assertThat(salvo.getValue().getEmail()).isEqualTo("maria@loja.com");
        assertThat(salvo.getValue().getSenhaHash()).isEqualTo("hash");
    }

    @Test
    void guardaSomenteOHashDaSenha() {
        ClienteServiceImpl comBcrypt = new ClienteServiceImpl(repository, new BCryptPasswordEncoder(4));
        when(repository.saveAndFlush(any())).thenAnswer(chamada -> chamada.getArgument(0));

        comBcrypt.cadastrar("Maria", "maria@loja.com", "senha-segura");

        ArgumentCaptor<Cliente> salvo = ArgumentCaptor.forClass(Cliente.class);
        verify(repository).saveAndFlush(salvo.capture());
        assertThat(salvo.getValue().getSenhaHash()).startsWith("$2").doesNotContain("senha-segura");
    }

    @Test
    void recusaEmailExistente() {
        when(repository.existsByEmail("maria@loja.com")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar("Maria", "maria@loja.com", "senha-segura"))
                .isInstanceOf(EmailJaCadastradoException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void consultaASituacaoPeloRepositorio() {
        when(repository.existsByIdAndAtivoTrue(1L)).thenReturn(true);

        assertThat(service.estaAtivo(1L)).isTrue();
        assertThat(service.estaAtivo(2L)).isFalse();
    }

    @Test
    void recusaEmailGravadoPorCadastroSimultaneo() {
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uk_cliente_email"));

        assertThatThrownBy(() -> service.cadastrar("Maria", "maria@loja.com", "senha-segura"))
                .isInstanceOf(EmailJaCadastradoException.class);
    }
}
