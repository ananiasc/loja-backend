package br.com.ananias.loja.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Estilo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    private String slug;

    private String imagemUrl;

    private int ordem;

    @Column(insertable = false, updatable = false)
    private boolean ativo = true;

    protected Estilo() {
    }

    public String getNome() {
        return nome;
    }

    public String getSlug() {
        return slug;
    }

    public String getImagemUrl() {
        return imagemUrl;
    }

    public boolean isAtivo() {
        return ativo;
    }
}
