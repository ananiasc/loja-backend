package br.com.ananias.loja;

import jakarta.servlet.ServletContext;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

public class PedidoSemTamanhoInformado extends AbstractMockHttpServletRequestBuilder<PedidoSemTamanhoInformado> {

    public PedidoSemTamanhoInformado(String rota) {
        super(HttpMethod.POST);
        uri(rota);
    }

    @Override
    protected MockHttpServletRequest createServletRequest(ServletContext contexto) {
        return new RequisicaoSemTamanhoInformado(contexto);
    }
}
