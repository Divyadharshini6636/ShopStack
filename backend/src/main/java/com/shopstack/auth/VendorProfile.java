package com.shopstack.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "vendor_profiles")
public class VendorProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private UserAccount user;
    @Column(name = "business_name", nullable = false, length = 160)
    private String businessName;
    @Column(name = "business_type", nullable = false, length = 80)
    private String businessType;
    @Column(name = "contact_phone", nullable = false, length = 32)
    private String contactPhone;
    @Column(name = "business_address", nullable = false, length = 500)
    private String businessAddress;
    @Column(name = "business_description", nullable = false, length = 2000)
    private String businessDescription = "";
    @Column(name = "logo_url", length = 1000)
    private String logoUrl;
    @Column(nullable = false, length = 24)
    @Enumerated(EnumType.STRING)
    private VendorApplicationStatus status = VendorApplicationStatus.PENDING;
    @Column(name = "reviewed_at") private Instant reviewedAt;
    @Column(name = "reviewed_by") private Long reviewedBy;
    @Column(name = "review_note", length = 500) private String reviewNote;
    @Column(name = "commission_rate", nullable = false, precision = 5, scale = 2) private java.math.BigDecimal commissionRate = new java.math.BigDecimal("10.00");

    protected VendorProfile() {}
    public VendorProfile(UserAccount user, String businessName, String businessType, String contactPhone, String businessAddress) {
        this.user = user; this.businessName = businessName; this.businessType = businessType;
        this.contactPhone = contactPhone; this.businessAddress = businessAddress;
    }
    public Long getId() { return id; }
    public UserAccount getUser() { return user; }
    public String getBusinessName() { return businessName; }
    public String getBusinessType() { return businessType; }
    public String getContactPhone() { return contactPhone; }
    public String getBusinessAddress() { return businessAddress; }
    public String getBusinessDescription() { return businessDescription; }
    public String getLogoUrl() { return logoUrl; }
    public VendorApplicationStatus getStatus() { return status; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Long getReviewedBy() { return reviewedBy; }
    public String getReviewNote() { return reviewNote; }
    public java.math.BigDecimal getCommissionRate() { return commissionRate; }
    public void setCommissionRate(java.math.BigDecimal commissionRate) { this.commissionRate = commissionRate; }
    public void updateBusiness(String businessName, String businessType, String contactPhone, String businessAddress) {
        this.businessName = businessName; this.businessType = businessType;
        this.contactPhone = contactPhone; this.businessAddress = businessAddress;
    }
    public void updateProfile(String businessName, String businessType, String contactPhone, String businessAddress, String description, String logoUrl) {
        updateBusiness(businessName, businessType, contactPhone, businessAddress);
        this.businessDescription = description == null ? "" : description.trim();
        this.logoUrl = logoUrl == null || logoUrl.isBlank() ? null : logoUrl.trim();
    }
    public void review(VendorApplicationStatus decision, Long administratorId, String note) {
        if (decision == VendorApplicationStatus.PENDING) throw new IllegalArgumentException("Review decision must be APPROVED or REJECTED");
        if (status != VendorApplicationStatus.PENDING) throw new IllegalStateException("Only pending applications can be reviewed");
        status = decision; reviewedAt = Instant.now(); reviewedBy = administratorId; reviewNote = note;
    }
}
