package br.com.ananias.loja.config;

import br.com.ananias.loja.repository.ClienteRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

class ConversorDoTokenDeCliente implements Converter<Jwt, AbstractAuthenticationToken> {

    private final ClienteRepository clientes;
    private final JwtAuthenticationConverter padrao = new JwtAuthenticationConverter();

    ConversorDoTokenDeCliente(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        if (!clientes.existsByIdAndAtivoTrue(idDoCliente(jwt))) {
            throw new InvalidBearerTokenException("Cliente inativo");
        }
        return padrao.convert(jwt);
    }

    private static Long idDoCliente(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException erro) {
            throw new InvalidBearerTokenException("Token sem cliente");
        }
    }
}
