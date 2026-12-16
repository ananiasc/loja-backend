package br.com.ananias.loja.repository;

import br.com.ananias.loja.model.Estilo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EstiloRepository extends JpaRepository<Estilo, Long> {

    List<Estilo> findByAtivoTrueOrderByOrdemAscIdAsc();
}
