package br.com.ananias.loja.repository;

import br.com.ananias.loja.model.Secao;
import br.com.ananias.loja.model.TipoSecao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SecaoRepository extends JpaRepository<Secao, Long> {

    List<Secao> findByAtivaTrueOrderByOrdemAscIdAsc();

    Optional<Secao> findBySlugAndTipoAndAtivaTrue(String slug, TipoSecao tipo);
}
