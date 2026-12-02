package edu.institution.ims.industrymentor;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IndustryMentorDirectMessageRepository extends JpaRepository<IndustryMentorDirectMessage, Long> {
    List<IndustryMentorDirectMessage> findAllByIndustryMentorUserIdOrderByCreatedAtAscIdAsc(Long industryMentorUserId);
    List<IndustryMentorDirectMessage> findAllByOrderByCreatedAtAscIdAsc();
    List<IndustryMentorDirectMessage> findAllByIndustryMentorUserIdAndSenderRoleAndReadAtIsNull(Long industryMentorUserId, String senderRole);
}
