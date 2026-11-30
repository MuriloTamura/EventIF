package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    List<Evento> findByStatus(StatusEvento status);

    Page<Evento> findByStatusOrderByDataInicioAsc(StatusEvento status, Pageable pageable);

    Page<Evento> findByStatusAndCategoriaIdOrderByDataInicioAsc(StatusEvento status, Long categoriaId, Pageable pageable);

    List<Evento> findByOrganizadorIdOrderByDataInicioDesc(Long organizadorId);
}
