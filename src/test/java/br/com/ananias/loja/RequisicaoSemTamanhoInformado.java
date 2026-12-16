package br.com.ananias.loja;

import jakarta.servlet.ServletContext;
import org.springframework.mock.web.MockHttpServletRequest;

public class RequisicaoSemTamanhoInformado extends MockHttpServletRequest {

    public RequisicaoSemTamanhoInformado(ServletContext contexto) {
        super(contexto);
    }

    @Override
    public int getContentLength() {
        return -1;
    }

    @Override
    public long getContentLengthLong() {
        return -1;
    }
}
