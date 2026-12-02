package edu.institution.ims.industrymentor;

import edu.institution.ims.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "industry_mentor_profiles")
public class IndustryMentorProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(length = 150)
    private String name;

    @Column(name = "company_name", length = 200)
    private String companyName;

    @Column(length = 150)
    private String designation;

    @Column(length = 30)
    private String phone;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected IndustryMentorProfile() {}

    public IndustryMentorProfile(User user, String name, String companyName, String designation, String phone) {
        this.user = user;
        this.name = name;
        this.companyName = companyName;
        this.designation = designation;
        this.phone = phone;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateDetails(String name, String companyName, String designation, String phone) {
        this.name = name;
        this.companyName = companyName;
        this.designation = designation;
        this.phone = phone;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getName() { return name; }
    public String getCompanyName() { return companyName; }
    public String getDesignation() { return designation; }
    public String getPhone() { return phone; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
