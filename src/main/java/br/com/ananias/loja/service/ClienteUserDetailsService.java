package br.com.ananias.loja.service;

import br.com.ananias.loja.model.ClienteAutenticado;
import br.com.ananias.loja.repository.ClienteRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ClienteUserDetailsService implements UserDetailsService {

    private final ClienteRepository repository;

    public ClienteUserDetailsService(ClienteRepository repository) {
        this.repository = repository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return repository.findByEmail(ClienteService.normalizar(email))
                .map(ClienteAutenticado::de)
                .orElseThrow(() -> new UsernameNotFoundException("Cliente não encontrado"));
    }
}
