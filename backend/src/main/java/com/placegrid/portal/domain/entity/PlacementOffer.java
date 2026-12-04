package com.placegrid.portal.domain.entity;

import com.placegrid.portal.domain.enums.OfferStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "placement_offers")
public class PlacementOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private JobApplication application;

    @Column(name = "offered_ctc_lpa", nullable = false, precision = 6, scale = 2)
    private BigDecimal offeredCtcLpa;

    @Column(name = "role_title", nullable = false, length = 200)
    private String roleTitle;

    @Column(name = "joining_date")
    private LocalDate joiningDate;

    @Column(name = "offer_expires_at")
    private Instant offerExpiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OfferStatus status = OfferStatus.EXTENDED;

    @Column(columnDefinition = "LONGTEXT")
    private String notes;

    @Column(name = "extended_at", nullable = false, updatable = false)
    private Instant extendedAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @PrePersist
    void onCreate() {
        this.extendedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public JobApplication getApplication() { return application; }
    public void setApplication(JobApplication application) { this.application = application; }
    public BigDecimal getOfferedCtcLpa() { return offeredCtcLpa; }
    public void setOfferedCtcLpa(BigDecimal offeredCtcLpa) { this.offeredCtcLpa = offeredCtcLpa; }
    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }
    public Instant getOfferExpiresAt() { return offerExpiresAt; }
    public void setOfferExpiresAt(Instant offerExpiresAt) { this.offerExpiresAt = offerExpiresAt; }
    public OfferStatus getStatus() { return status; }
    public void setStatus(OfferStatus status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getExtendedAt() { return extendedAt; }
    public void setExtendedAt(Instant extendedAt) { this.extendedAt = extendedAt; }
    public Instant getRespondedAt() { return respondedAt; }
    public void setRespondedAt(Instant respondedAt) { this.respondedAt = respondedAt; }
}
