package br.com.ananias.loja.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class Secao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String slug;

    private String titulo;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    private TipoSecao tipo;

    private int ordem;

    private boolean ativa;

    protected Secao() {
    }

    public Long getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getTitulo() {
        return titulo;
    }

    public TipoSecao getTipo() {
        return tipo;
    }
}
