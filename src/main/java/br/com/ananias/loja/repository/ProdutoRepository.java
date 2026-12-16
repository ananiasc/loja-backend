package br.com.ananias.loja.repository;

import br.com.ananias.loja.model.Produto;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    @EntityGraph(attributePaths = "categoria")
    @Query("""
            select p from Produto p
            where p.ativo = true
              and p.categoria.ativo = true
              and (:categoria = '' or p.categoria.slug = :categoria)
              and (:busca = '' or locate(lower(:busca), lower(p.nome)) > 0)
            """)
    Page<Produto> pesquisar(String busca, String categoria, Pageable pagina);

    @EntityGraph(attributePaths = "categoria")
    Optional<Produto> findByIdAndAtivoTrueAndCategoriaAtivoTrue(Long id);

    @Query("""
            select p from SecaoProduto sp
            join sp.produto p
            join fetch p.categoria
            where sp.secao.id = :secaoId
              and p.ativo = true
              and p.categoria.ativo = true
            order by sp.ordem, sp.id
            """)
    List<Produto> listarDaSecao(Long secaoId, Limit limite);
}
