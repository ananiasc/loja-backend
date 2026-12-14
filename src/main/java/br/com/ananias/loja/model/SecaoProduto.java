package br.com.ananias.loja.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class SecaoProduto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Secao secao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Produto produto;

    private int ordem;

    protected SecaoProduto() {
    }
}
