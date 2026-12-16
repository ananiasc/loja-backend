package br.com.ananias.loja.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    private String descricao;

    private BigDecimal preco;

    private BigDecimal precoOriginal;

    private BigDecimal nota;

    private int estoque;

    private String imagemUrl;

    private boolean ativo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Categoria categoria;

    protected Produto() {
    }

    public Produto(String nome, String descricao, BigDecimal preco, int estoque, Categoria categoria) {
        this.nome = nome;
        this.descricao = descricao;
        this.preco = preco;
        this.estoque = estoque;
        this.categoria = categoria;
        this.ativo = true;
        this.nota = new BigDecimal("0.0");
    }

    public void desativar() {
        ativo = false;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public BigDecimal getPrecoOriginal() {
        return precoOriginal;
    }

    public Integer getPercentualDesconto() {
        if (precoOriginal == null) {
            return null;
        }
        return precoOriginal.subtract(preco)
                .multiply(BigDecimal.valueOf(100))
                .divide(precoOriginal, 0, RoundingMode.HALF_UP)
                .intValue();
    }

    public BigDecimal getNota() {
        return nota;
    }

    public int getEstoque() {
        return estoque;
    }

    public String getImagemUrl() {
        return imagemUrl;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Categoria getCategoria() {
        return categoria;
    }
}
