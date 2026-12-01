package br.ifce.eventif.repository;

import br.ifce.eventif.model.Inscricao;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {

    boolean existsByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);

    Optional<Inscricao> findByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);

    long countByAtividadeIdAndListaEsperaFalse(Long atividadeId);

    long countByAtividadeIdAndListaEsperaTrue(Long atividadeId);

    List<Inscricao> findByAtividadeIdOrderByListaEsperaAscDataHoraAsc(Long atividadeId);

    Optional<Inscricao> findFirstByAtividadeIdAndListaEsperaTrueOrderByDataHoraAsc(Long atividadeId);

    @Query("""
            select i from Inscricao i
            join fetch i.atividade a
            join fetch a.evento e
            where i.usuario.id = :usuarioId
            order by a.inicio asc
            """)
    List<Inscricao> findDoUsuario(@Param("usuarioId") Long usuarioId);

    @Query("""
            select i from Inscricao i
            join fetch i.atividade a
            where i.usuario.id = :usuarioId
              and a.evento.id = :eventoId
              and i.presente = true
            order by a.inicio asc
            """)
    List<Inscricao> findComPresenca(@Param("usuarioId") Long usuarioId, @Param("eventoId") Long eventoId);

    @Query("""
            select i from Inscricao i
            join fetch i.atividade a
            where i.usuario.id = :usuarioId
              and a.id <> :atividadeId
              and a.inicio < :fim
              and a.fim > :inicio
            """)
    List<Inscricao> findConflitantes(@Param("usuarioId") Long usuarioId,
                                     @Param("atividadeId") Long atividadeId,
                                     @Param("inicio") LocalDateTime inicio,
                                     @Param("fim") LocalDateTime fim);

    @Query("select i.atividade.id from Inscricao i where i.usuario.id = :usuarioId and i.atividade.evento.id = :eventoId")
    List<Long> findIdsAtividadesDoUsuarioNoEvento(@Param("usuarioId") Long usuarioId, @Param("eventoId") Long eventoId);

    boolean existsByAtividadeId(Long atividadeId);

    boolean existsByAtividadeEventoId(Long eventoId);
}
