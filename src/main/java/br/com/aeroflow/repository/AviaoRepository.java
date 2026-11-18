package br.com.aeroflow.repository;

import br.com.aeroflow.model.Aviao;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AviaoRepository extends JpaRepository<Aviao, Long> {
    List<Aviao> findAllByOrderByIdAsc();
    Optional<Aviao> findByMatriculaIgnoreCase(String matricula);
    boolean existsByMatriculaIgnoreCase(String matricula);
    boolean existsByMatriculaIgnoreCaseAndIdNot(String matricula, Long id);
    long countByStatus(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Aviao a where a.id = :id")
    Optional<Aviao> buscarParaAtualizar(@Param("id") Long id);
}
