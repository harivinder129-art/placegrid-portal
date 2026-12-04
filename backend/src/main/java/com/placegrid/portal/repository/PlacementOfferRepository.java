package com.placegrid.portal.repository;

import com.placegrid.portal.domain.entity.PlacementOffer;
import com.placegrid.portal.domain.enums.OfferStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlacementOfferRepository extends JpaRepository<PlacementOffer, Long> {
    Optional<PlacementOffer> findByApplicationId(Long applicationId);
    List<PlacementOffer> findByApplicationCandidateIdOrderByExtendedAtDesc(Long candidateId);
    List<PlacementOffer> findByApplicationJobRecruiterIdOrderByExtendedAtDesc(Long recruiterId);
    List<PlacementOffer> findAllByOrderByExtendedAtDesc();
    long countByStatus(OfferStatus status);
}
