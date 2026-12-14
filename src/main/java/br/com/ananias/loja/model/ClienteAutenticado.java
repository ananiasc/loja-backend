package br.com.ananias.loja.model;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public record ClienteAutenticado(Long id, String email, String senhaHash) implements UserDetails {

    public static ClienteAutenticado de(Cliente cliente) {
        return new ClienteAutenticado(cliente.getId(), cliente.getEmail(), cliente.getSenhaHash());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
