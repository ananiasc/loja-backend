package br.com.ananias.loja.repository;

import br.com.ananias.loja.model.Produto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    @EntityGraph(attributePaths = "categoria")
    @Query("""
            select p from Produto p
            where p.ativo = true
              and (:categoria = '' or p.categoria.slug = :categoria)
              and (:busca = '' or locate(lower(:busca), lower(p.nome)) > 0)
            """)
    Page<Produto> pesquisar(String busca, String categoria, Pageable pagina);

    @EntityGraph(attributePaths = "categoria")
    Optional<Produto> findByIdAndAtivoTrue(Long id);
}
