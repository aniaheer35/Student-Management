export type RoleName = "ROLE_ADMIN" | "ROLE_FACULTY" | "ROLE_STUDENT";

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  errors?: Record<string, string>;
  timestamp?: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface UserProfile {
  id: number | null;
  username: string;
  email: string;
  fullName: string;
  active: boolean;
  roles: RoleName[];
  studentId: number | null;
  facultyId: number | null;
  createdAt?: string;
}

export interface Department {
  id: number;
  code: string;
  name: string;
  description?: string;
  headOfDepartment?: string;
  status: "ACTIVE" | "ARCHIVED";
  studentCount: number;
  facultyCount: number;
  courseCount: number;
  createdAt?: string;
}

export interface Faculty {
  id: number;
  employeeCode: string;
  fullName: string;
  email: string;
  phone?: string;
  departmentId: number;
  departmentName: string;
  departmentCode: string;
  designation: string;
  specialization?: string;
  joiningDate?: string;
  employmentStatus: "ACTIVE" | "ON_LEAVE" | "ARCHIVED";
  assignedCoursesCount: number;
  createdAt?: string;
}

export interface Student {
  id: number;
  rollNumber?: string;
  name: string;
  email: string;
  phone?: string;
  dateOfBirth?: string;
  gender?: string;
  departmentId?: number;
  departmentName?: string;
  departmentCode?: string;
  program?: string;
  semester?: number;
  academicYear?: string;
  admissionDate?: string;
  address?: string;
  guardianName?: string;
  guardianContact?: string;
  enrollmentStatus: "ACTIVE" | "INACTIVE" | "GRADUATED" | "ARCHIVED";
  attendancePercentage?: number | null;
  createdAt?: string;
  updatedAt?: string;
}

export interface AcademicCourse {
  id: number;
  courseCode: string;
  courseName: string;
  description?: string;
  departmentId: number;
  departmentName: string;
  departmentCode: string;
  facultyId?: number | null;
  facultyName?: string | null;
  credits: number;
  semester: number;
  academicYear: string;
  maxCapacity: number;
  enrolledCount: number;
  status: "ACTIVE" | "ARCHIVED";
  createdAt?: string;
}

export interface Enrollment {
  id: number;
  studentId: number;
  studentName: string;
  studentRollNumber?: string;
  academicCourseId: number;
  courseCode: string;
  courseName: string;
  departmentName?: string;
  credits: number;
  semester: number;
  academicYear: string;
  enrollmentDate: string;
  status: "ENROLLED" | "COMPLETED" | "CANCELLED";
}

export type AttendanceStatus = "PRESENT" | "ABSENT" | "LATE" | "EXCUSED";

export interface AttendanceRecord {
  id: number;
  sessionId: number;
  academicCourseId: number;
  courseCode: string;
  courseName: string;
  sessionDate: string;
  topic?: string;
  studentId: number;
  studentName: string;
  studentRollNumber?: string;
  status: AttendanceStatus;
  remarks?: string;
}

export interface ClassSession {
  id: number;
  academicCourseId: number;
  courseCode: string;
  courseName: string;
  facultyId?: number;
  facultyName?: string;
  sessionDate: string;
  topic?: string;
  presentCount: number;
  totalMarked: number;
}

export interface StudentAttendanceSummary {
  studentId: number;
  studentName: string;
  rollNumber?: string;
  totalSessions: number;
  presentCount: number;
  lateCount: number;
  excusedCount: number;
  absentCount: number;
  attendancePercentage: number;
  belowThreshold: boolean;
}

export type ExamType = "QUIZ" | "ASSIGNMENT" | "MID_SEMESTER" | "END_SEMESTER" | "PRACTICAL";

export interface Examination {
  id: number;
  name: string;
  examType: ExamType;
  academicCourseId: number;
  courseCode: string;
  courseName: string;
  semester: number;
  academicYear: string;
  examDate: string;
  maxMarks: number;
  passingMarks: number;
  weightage?: number;
  resultsPublished: boolean;
  gradedCount: number;
}

export interface Grade {
  id: number;
  examinationId: number;
  examinationName: string;
  examType: ExamType;
  examDate: string;
  academicCourseId: number;
  courseCode: string;
  courseName: string;
  semester: number;
  academicYear: string;
  studentId: number;
  studentName: string;
  studentRollNumber?: string;
  marksObtained: number;
  maxMarks: number;
  passingMarks: number;
  percentage: number;
  letterGrade: string;
  passed: boolean;
  resultsPublished: boolean;
  remarks?: string;
}

export type DayOfWeek = "MONDAY" | "TUESDAY" | "WEDNESDAY" | "THURSDAY" | "FRIDAY" | "SATURDAY" | "SUNDAY";

export interface TimetableEntry {
  id: number;
  academicCourseId: number;
  courseCode: string;
  courseName: string;
  facultyId?: number | null;
  facultyName?: string | null;
  departmentId: number;
  departmentCode: string;
  departmentName: string;
  semester: number;
  academicTerm: string;
  dayOfWeek: DayOfWeek;
  startTime: string;
  endTime: string;
  classroom: string;
}

export type FeeCategory = "TUITION" | "HOSTEL" | "EXAMINATION" | "LIBRARY" | "OTHER";
export type FeeStatus = "UNPAID" | "PARTIALLY_PAID" | "PAID" | "OVERDUE";

export interface FeeRecord {
  id: number;
  studentId: number;
  studentName: string;
  studentRollNumber?: string;
  departmentName?: string;
  feeCategory: FeeCategory;
  academicYear: string;
  semester: number;
  totalAmount: number;
  paidAmount: number;
  outstandingBalance: number;
  dueDate: string;
  status: FeeStatus;
  notes?: string;
  createdAt?: string;
}

export interface PaymentRecord {
  id: number;
  feeRecordId: number;
  studentId: number;
  studentName: string;
  studentRollNumber?: string;
  amount: number;
  paymentReference: string;
  paymentMethod: string;
  paymentDate: string;
  recordedByUsername: string;
  notes?: string;
}

export interface Announcement {
  id: number;
  title: string;
  description: string;
  category: "ACADEMIC" | "EXAMINATION" | "ADMINISTRATIVE" | "EVENTS" | "GENERAL";
  priority: "LOW" | "NORMAL" | "HIGH" | "URGENT";
  targetAudience: "ALL" | "STUDENTS" | "FACULTY" | "DEPARTMENT";
  departmentId?: number | null;
  departmentName?: string | null;
  createdByName: string;
  publishDate?: string;
  expiryDate?: string;
  status: "DRAFT" | "PUBLISHED" | "ARCHIVED";
  createdAt: string;
}

export interface NotificationItem {
  id: number;
  title: string;
  message: string;
  type: string;
  link?: string;
  read: boolean;
  createdAt: string;
}

export interface ActivityLog {
  id: number;
  action: string;
  entityType: string;
  entityId?: string;
  actorUsername: string;
  actorRole?: string;
  description: string;
  createdAt: string;
}

export interface DashboardData {
  role: RoleName;
  academicYear: string;
  kpis: {
    totalStudents: number;
    activeStudents: number;
    totalFaculty: number;
    activeCourses: number;
    averageAttendance: number | null;
    pendingFees: number;
  };
  monthlyEnrollmentTrend: { name: string; value: number }[];
  studentsByDepartment: { name: string; value: number }[];
  attendanceOverview: { label: string; present: number; absent: number; late: number; excused: number; percentage: number }[];
  gradeDistribution: { name: string; value: number }[];
  feeCollectionOverview: { category: string; collected: number; pending: number }[];
  courseEnrollmentDistribution: { courseCode: string; courseName: string; enrolled: number; capacity: number }[];
  recentStudents: Student[];
  upcomingExaminations: Examination[];
  recentAnnouncements: Announcement[];
  upcomingClasses: TimetableEntry[];
  recentActivity: ActivityLog[];
  lowAttendanceStudents: StudentAttendanceSummary[];
}

export interface ReportsData {
  totalStudents: number;
  totalEnrollments: number;
  averageAttendance: number | null;
  passPercentage: number | null;
  totalFeesBilled: number;
  totalFeesCollected: number;
  totalOutstandingFees: number;
  departmentDistribution: { name: string; value: number }[];
  courseEnrollmentReport: { courseCode: string; courseName: string; enrolled: number; capacity: number }[];
  courseAttendanceReport: { courseCode: string; courseName: string; totalRecords: number; attendancePercentage: number }[];
  coursePerformanceReport: { courseCode: string; courseName: string; gradedStudents: number; averagePercentage: number; highestMarks: number; passPercentage: number }[];
  facultyWorkloadReport: { employeeCode: string; facultyName: string; departmentName: string; coursesAssigned: number; weeklyHours: number }[];
  feeCollectionReport: { category: string; collected: number; pending: number }[];
}

export interface GlobalSearchResult {
  students: { id: number; title: string; subtitle: string; route: string }[];
  faculty: { id: number; title: string; subtitle: string; route: string }[];
  departments: { id: number; title: string; subtitle: string; route: string }[];
  courses: { id: number; title: string; subtitle: string; route: string }[];
  announcements: { id: number; title: string; subtitle: string; route: string }[];
}
