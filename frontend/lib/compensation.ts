export interface ChartSlice {
  id: string;
  label: string;
  value: number;
  count: number;
  percentage: number;
  color: string;
  formattedValue: string;
  tooltipText: string;
}

export interface CompensationStats {
  totalStipend: number;
  highestStipend: number;
  lowestStipend: number;
  ppoStudentsCount: number;
  ppoOffersCount: number;
  totalPpoPackage: number;
  highestPpoPackage: number;
  lowestPpoPackage: number;
  averagePpoPackage: number;
  stipendStudentsCount: number;
  paidInternshipsCount: number;
  totalStudentsInSession: number;
  chartDistributions: Record<string, ChartSlice[]>;
}

export interface CompensationStudent {
  studentId: number;
  studentName: string;
  uid: string;
  companyName: string;
  internshipNumber: number;
  facultyMentor: string;
  stipendAmount: number;
  ppoStatus: "OFFERED" | "NOT_OFFERED" | "PENDING";
  offeredPackage: number | null;
}

export function formatINR(amount: number | null | undefined): string {
  if (amount == null || isNaN(amount)) return "₹0";
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(amount);
}

export function formatCompactINR(amount: number | null | undefined): string {
  if (amount == null || isNaN(amount) || amount === 0) return "₹0";
  if (amount >= 10000000) {
    return `₹${(amount / 10000000).toFixed(2)} Cr`;
  }
  if (amount >= 100000) {
    return `₹${(amount / 100000).toFixed(2)} LPA`;
  }
  if (amount >= 1000) {
    return `₹${(amount / 1000).toFixed(1)}k`;
  }
  return formatINR(amount);
}
