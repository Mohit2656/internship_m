UPDATE student_notifications
SET action_url = '/industry-mentor/direct-messages'
WHERE notification_type = 'INDUSTRY_DIRECT_MESSAGE'
  AND action_url = '/industry-mentor/feedback?tab=direct-messages';
