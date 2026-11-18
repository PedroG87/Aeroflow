package br.com.aeroflow.repository;

import br.com.aeroflow.model.Favorito;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FavoritoRepository extends JpaRepository<Favorito, Long> {
    boolean existsByUsuarioIdAndAviaoId(Long usuarioId, Long aviaoId);
    Optional<Favorito> findByUsuarioIdAndAviaoId(Long usuarioId, Long aviaoId);
    long countByUsuarioId(Long usuarioId);
    boolean existsByAviaoId(Long aviaoId);

    @EntityGraph(attributePaths = "aviao")
    List<Favorito> findByUsuarioIdOrderByIdDesc(Long usuarioId);
}
