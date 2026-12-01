export type Breakdown = { value: string; label: string; count: number };

export type DashboardSummary = {
  students: { total: number; profileComplete: number; profileIncomplete: number };
  internshipProgress: { secured: number; notSecured: number; diaryIssued: number };
  sources: Breakdown[];
  companyTypes: Breakdown[];
  internshipModes: Breakdown[];
  stipend: { total: number; paid: number; unpaid: number; averagePaidMonthlyStipend: number | null };
  fullTimeEmployment: { yes: number; no: number };
  topCompanies: { companyName: string; students: number }[];
};
