package br.com.aeroflow.repository;

import br.com.aeroflow.model.Aviao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AviaoRepository extends JpaRepository<Aviao, Long> {
    List<Aviao> findAllByOrderByIdAsc();
    Optional<Aviao> findByMatriculaIgnoreCase(String matricula);
    boolean existsByMatriculaIgnoreCase(String matricula);
    long countByStatus(String status);
}
