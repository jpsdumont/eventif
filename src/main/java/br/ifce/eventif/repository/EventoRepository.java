package br.ifce.eventif.repository;

import br.ifce.eventif.model.Evento;
import br.ifce.eventif.model.StatusEvento;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    /** Consulta derivada. */
    List<Evento> findByStatus(StatusEvento status);

    /** Consultas paginadas (RF09). */
    @EntityGraph(attributePaths = "categoria")
    Page<Evento> findByStatus(StatusEvento status, Pageable pageable);

    @EntityGraph(attributePaths = "categoria")
    Page<Evento> findByStatusAndCategoriaId(StatusEvento status, Long categoriaId, Pageable pageable);

    @EntityGraph(attributePaths = "categoria")
    List<Evento> findByOrganizadorIdOrderByDataInicioDesc(Long organizadorId);

    boolean existsByCategoriaId(Long categoriaId);
}
