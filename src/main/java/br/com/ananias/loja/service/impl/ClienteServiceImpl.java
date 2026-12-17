package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.exception.EmailJaCadastradoException;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.Cliente;
import br.com.ananias.loja.repository.ClienteRepository;
import br.com.ananias.loja.service.ClienteService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository repository;
    private final PasswordEncoder passwordEncoder;

    public ClienteServiceImpl(ClienteRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public ClienteResponse cadastrar(String nome, String email, String senha) {
        String emailNormalizado = ClienteService.normalizar(email);
        if (repository.existsByEmail(emailNormalizado)) {
            throw new EmailJaCadastradoException();
        }
        Cliente cliente = new Cliente(nome.strip(), emailNormalizado, passwordEncoder.encode(senha));
        try {
            return ClienteResponse.de(repository.saveAndFlush(cliente));
        } catch (DataIntegrityViolationException erro) {
            throw new EmailJaCadastradoException();
        }
    }

    @Override
    public ClienteResponse buscar(Long id) {
        return repository.findById(id)
                .map(ClienteResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrado"));
    }

    @Override
    public boolean estaAtivo(Long id) {
        return repository.existsByIdAndAtivoTrue(id);
    }
}
