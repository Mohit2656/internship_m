package edu.institution.ims.industrymentor;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;

public interface IndustryMentorFeedbackReplyRepository extends JpaRepository<IndustryMentorFeedbackReply, Long> {
    List<IndustryMentorFeedbackReply> findAllByFeedbackIdInOrderByRepliedAtAsc(Collection<Long> feedbackIds);
}
