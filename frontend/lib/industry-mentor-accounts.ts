import { AssignmentStudent } from "@/lib/mentor-assignments";

export interface IndustryMentorAccount {
  id: number;
  userId: number;
  name: string | null;
  email: string;
  companyName: string | null;
  designation: string | null;
  phone: string | null;
  active: boolean;
  mustChangePassword: boolean;
  academicSessionId: number | null;
  assignedStudentCount: number;
  createdAt: string;
}

export interface IndustryMentorAccountInput {
  email: string;
  password: string;
  name?: string;
  companyName?: string;
}

export interface IndustryMentorAssignmentWorkspace {
  mentor: IndustryMentorAccount;
  assignedStudents: AssignmentStudent[];
  availableStudents: AssignmentStudent[];
  totalStudents: number;
  assignedStudentsCount: number;
  unassignedStudentsCount: number;
}

export interface StudentInternshipOption {
  internshipNumber: number;
  companyName: string | null;
}

export interface IndustryMentorStudentRow {
  userId: number;
  name: string | null;
  uid: string | null;
  email: string;
  mobileNumber: string | null;
  localAddress: string | null;
  branchLabel: string | null;
  semester: number | null;
  taskCount: number;
  feedbackCount: number;
  internships?: StudentInternshipOption[];
}

export interface IndustryMentorTask {
  id: number;
  industryMentorUserId: number;
  industryMentorName: string;
  industryMentorEmail: string;
  companyName: string | null;
  studentUserId: number;
  studentName: string;
  studentUid: string | null;
  studentEmail: string;
  academicSessionId: number | null;
  title: string;
  description: string | null;
  dueDate: string | null;
  priority: "LOW" | "MEDIUM" | "HIGH";
  status: "ASSIGNED" | "IN_PROGRESS" | "COMPLETED";
  progressNotes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface FeedbackReplyItem {
  id: number;
  repliedByUserId: number;
  repliedByName: string;
  repliedByRole: string;
  replyText: string;
  repliedAt: string;
}

export interface FeedbackAcknowledgementItem {
  acknowledgedByUserId: number;
  acknowledgedByName: string;
  acknowledgedByRole: string;
  acknowledgedAt: string;
}

export interface IndustryMentorFeedback {
  id: number;
  industryMentorUserId: number;
  industryMentorName: string;
  industryMentorEmail: string;
  companyName: string | null;
  studentUserId: number;
  studentName: string;
  studentUid: string | null;
  studentEmail: string;
  internshipCompanyName: string | null;
  academicSessionId: number | null;
  internshipNumber?: number;
  rating: number | null;
  feedbackText: string;
  strengths: string | null;
  areasForImprovement: string | null;
  createdAt: string;
  acknowledged: boolean;
  acknowledgedAt: string | null;
  replies?: FeedbackReplyItem[];
  acknowledgements?: FeedbackAcknowledgementItem[];
}

export interface IndustryMentorDirectMessage {
  id: number;
  industryMentorUserId: number;
  industryMentorName: string;
  senderUserId: number;
  senderName: string;
  senderRole: string;
  messageText: string;
  createdAt: string;
  acknowledged: boolean;
  acknowledgedAt: string | null;
  acknowledgedByName: string | null;
  read: boolean;
  readAt: string | null;
}
