package edu.institution.ims.industrymentor;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IndustryMentorProfileRepository extends JpaRepository<IndustryMentorProfile, Long> {
    Optional<IndustryMentorProfile> findByUserId(Long userId);
    List<IndustryMentorProfile> findAllByOrderByIdDesc();
}
