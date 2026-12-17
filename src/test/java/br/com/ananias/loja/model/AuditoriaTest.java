package br.com.ananias.loja.model;

import jakarta.persistence.Column;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import org.hibernate.envers.AuditTable;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.hibernate.envers.RevisionEntity;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuditoriaTest {

    @Test
    void clienteEAuditadoComAsFlagsEmAuditoria() {
        Audited auditado = Cliente.class.getAnnotation(Audited.class);
        AuditTable tabela = Cliente.class.getAnnotation(AuditTable.class);

        assertThat(auditado.withModifiedFlag()).isTrue();
        assertThat(tabela.value()).isEqualTo("cliente_aud");
        assertThat(tabela.schema()).isEqualTo("auditoria");
    }

    @Test
    void senhaNaoEntraNaAuditoria() throws Exception {
        assertThat(Cliente.class.getDeclaredField("senhaHash").isAnnotationPresent(NotAudited.class)).isTrue();
    }

    @Test
    void nenhumCampoAuditadoDoClienteDeixaDeSerIncluido() {
        List<String> foraDaInclusao = Arrays.stream(Cliente.class.getDeclaredFields())
                .filter(campo -> !campo.isAnnotationPresent(NotAudited.class))
                .filter(AuditoriaTest::foraDaInclusao)
                .map(Field::getName)
                .toList();

        assertThat(foraDaInclusao).isEmpty();
    }

    @Test
    void ativoNaoEAlteradoPeloBackend() throws Exception {
        assertThat(Cliente.class.getDeclaredField("ativo").getAnnotation(Column.class).updatable()).isFalse();
    }

    @Test
    void revisaoUsaARevinfoEASequenceDoBackoffice() throws Exception {
        Table tabela = Revisao.class.getAnnotation(Table.class);
        SequenceGenerator sequence = Revisao.class.getDeclaredField("numero").getAnnotation(SequenceGenerator.class);

        assertThat(Revisao.class.isAnnotationPresent(RevisionEntity.class)).isTrue();
        assertThat(tabela.schema()).isEqualTo("auditoria_backoffice");
        assertThat(tabela.name()).isEqualTo("revinfo");
        assertThat(sequence.schema()).isEqualTo("auditoria_backoffice");
        assertThat(sequence.sequenceName()).isEqualTo("revinfo_seq");
        assertThat(sequence.allocationSize()).isEqualTo(1);
    }

    @Test
    void revisaoDoSiteNaoTemLogin() {
        assertThat(new Revisao().getLogin()).isNull();
    }

    private static boolean foraDaInclusao(Field campo) {
        Column coluna = campo.getAnnotation(Column.class);
        return coluna != null && !coluna.insertable();
    }
}
