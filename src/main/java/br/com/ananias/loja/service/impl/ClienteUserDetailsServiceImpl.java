package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.model.ClienteAutenticado;
import br.com.ananias.loja.repository.ClienteRepository;
import br.com.ananias.loja.service.ClienteService;
import br.com.ananias.loja.service.ClienteUserDetailsService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ClienteUserDetailsServiceImpl implements ClienteUserDetailsService {

    private final ClienteRepository repository;

    public ClienteUserDetailsServiceImpl(ClienteRepository repository) {
        this.repository = repository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return repository.findByEmail(ClienteService.normalizar(email))
                .map(ClienteAutenticado::de)
                .orElseThrow(() -> new UsernameNotFoundException("Cliente não encontrado"));
    }
}
