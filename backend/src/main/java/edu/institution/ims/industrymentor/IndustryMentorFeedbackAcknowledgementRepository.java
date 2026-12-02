package edu.institution.ims.industrymentor;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IndustryMentorFeedbackAcknowledgementRepository extends JpaRepository<IndustryMentorFeedbackAcknowledgement, Long> {
    Optional<IndustryMentorFeedbackAcknowledgement> findByFeedbackIdAndAcknowledgedByUserId(Long feedbackId, Long acknowledgedByUserId);
    List<IndustryMentorFeedbackAcknowledgement> findAllByAcknowledgedByUserIdAndFeedbackIdIn(Long acknowledgedByUserId, Collection<Long> feedbackIds);
    List<IndustryMentorFeedbackAcknowledgement> findAllByFeedbackIdInOrderByAcknowledgedAtAsc(Collection<Long> feedbackIds);
}
