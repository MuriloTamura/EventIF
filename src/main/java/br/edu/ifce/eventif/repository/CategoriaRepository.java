package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    List<Categoria> findAllByOrderByNomeAsc();
}
