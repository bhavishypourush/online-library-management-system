export type Role = 'ADMIN' | 'MEMBER';
export type AccountStatus = 'ACTIVE' | 'SUSPENDED';
export type TransactionStatus = 'ISSUED' | 'RETURNED' | 'OVERDUE';

export interface User {
  id: number;
  username?: string;
  fullName: string;
  email: string;
  role: Role;
  membershipCode?: string;
  phone?: string;
  department?: string;
  status: AccountStatus;
  createdAt?: string;
}

export interface Book {
  id: number;
  isbn: string;
  title: string;
  author: string;
  category: string;
  publisher?: string;
  publishYear?: number | null;
  shelfLocation?: string;
  totalCopies: number;
  availableCopies: number;
  active: boolean;
}

export interface BorrowTransaction {
  id: number;
  bookId: number;
  bookTitle: string;
  bookIsbn: string;
  memberId: number;
  memberName: string;
  memberEmail: string;
  membershipCode?: string;
  issuedBy: number;
  issuedByName: string;
  issueDate: string;
  dueDate: string;
  returnDate?: string | null;
  status: TransactionStatus;
  fineAmount: number;
  remarks?: string;
}

export interface NotificationItem {
  id: number;
  userId: number;
  title: string;
  message: string;
  type: string;
  read: boolean;
  relatedTransactionId?: number | null;
  createdAt: string;
}

export interface DashboardStats {
  totalBooks: number;
  totalCopies: number;
  availableCopies: number;
  totalMembers: number;
  activeMembers: number;
  currentlyIssued: number;
  overdueTransactions: number;
  totalFines: number;
}

export interface PagedResult<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
  categories?: string[];
}
