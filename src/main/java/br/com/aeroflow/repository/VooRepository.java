package br.com.aeroflow.repository;

import br.com.aeroflow.model.Voo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VooRepository extends JpaRepository<Voo, Long> {
    @EntityGraph(attributePaths = "aviao")
    List<Voo> findAllByOrderByHorarioAsc();

    boolean existsByCodigo(String codigo);
    boolean existsByAviaoId(Long aviaoId);
}
