package com.mutuelle.api.repository;

import com.mutuelle.api.entity.RaisonVersement;
import com.mutuelle.api.entity.StatutVersement;
import com.mutuelle.api.entity.Versement;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VersementRepository extends JpaRepository<Versement, String> {
    @Override
    @EntityGraph(attributePaths = "membre")
    List<Versement> findAll();

    @Override
    @EntityGraph(attributePaths = "membre")
    Optional<Versement> findById(String id);

    @EntityGraph(attributePaths = "membre")
    List<Versement> findByStatut(StatutVersement statut);

    @EntityGraph(attributePaths = "membre")
    List<Versement> findByMembreIdOrderByDateVersementDesc(String membreId);

    @EntityGraph(attributePaths = "membre")
    List<Versement> findByMembreIdAndRaisonOrderByDateVersementDesc(String membreId, RaisonVersement raison);

    @EntityGraph(attributePaths = "membre")
    List<Versement> findByRaisonOrderByDateVersementDesc(RaisonVersement raison);

    List<Versement> findByMembreIdAndRaisonAndStatut(String membreId, RaisonVersement raison, StatutVersement statut);

    boolean existsByDescriptionContaining(String fragment);
}
