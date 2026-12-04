package com.placegrid.portal.repository;

import com.placegrid.portal.domain.entity.CandidateProfile;
import com.placegrid.portal.domain.enums.PlacementStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateProfileRepository extends JpaRepository<CandidateProfile, Long> {
    Optional<CandidateProfile> findByUserId(Long userId);
    Optional<CandidateProfile> findByUserEmailIgnoreCase(String email);
    List<CandidateProfile> findAllByOrderByUpdatedAtDesc();
    long countByPlacementStatus(PlacementStatus status);
}
