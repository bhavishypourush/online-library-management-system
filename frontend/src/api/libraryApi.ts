import { apiRequest } from './client';
import { Book, BorrowTransaction, DashboardStats, NotificationItem, PagedResult, User } from '../types';

export interface AuthResponse {
  user: User;
  csrfToken: string;
}

export const authApi = {
  adminLogin: (username: string, password: string) =>
    apiRequest<AuthResponse>('/api/auth/admin/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    }),
  memberLogin: (username: string, password: string) =>
    apiRequest<AuthResponse>('/api/auth/member/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    }),
  me: () => apiRequest<AuthResponse>('/api/auth/me'),
  logout: () => apiRequest<{ message: string }>('/api/auth/logout', { method: 'POST' }),
};

export const bookApi = {
  listAdmin: (params: { q?: string; category?: string; availability?: string; includeInactive?: boolean; page?: number; size?: number }) => {
    const qs = new URLSearchParams();
    if (params.q) qs.set('q', params.q);
    if (params.category) qs.set('category', params.category);
    if (params.availability) qs.set('availability', params.availability);
    if (params.includeInactive) qs.set('includeInactive', 'true');
    if (params.page) qs.set('page', String(params.page));
    if (params.size) qs.set('size', String(params.size));
    return apiRequest<PagedResult<Book>>(`/api/admin/books?${qs.toString()}`);
  },
  listMember: (params: { q?: string; category?: string; availability?: string; page?: number; size?: number }) => {
    const qs = new URLSearchParams();
    if (params.q) qs.set('q', params.q);
    if (params.category) qs.set('category', params.category);
    if (params.availability) qs.set('availability', params.availability);
    if (params.page) qs.set('page', String(params.page));
    if (params.size) qs.set('size', String(params.size));
    return apiRequest<PagedResult<Book>>(`/api/member/books?${qs.toString()}`);
  },
  create: (book: Omit<Book, 'id' | 'active'>) =>
    apiRequest<Book>('/api/admin/books', { method: 'POST', body: JSON.stringify(book) }),
  update: (id: number, book: Partial<Book>) =>
    apiRequest<Book>(`/api/admin/books/${id}`, { method: 'PUT', body: JSON.stringify(book) }),
  remove: (id: number) =>
    apiRequest<{ message: string }>(`/api/admin/books/${id}`, { method: 'DELETE' }),
};

export const memberApi = {
  list: (params: { q?: string; status?: string; page?: number; size?: number }) => {
    const qs = new URLSearchParams();
    if (params.q) qs.set('q', params.q);
    if (params.status) qs.set('status', params.status);
    if (params.page) qs.set('page', String(params.page));
    if (params.size) qs.set('size', String(params.size));
    return apiRequest<PagedResult<User>>(`/api/admin/members?${qs.toString()}`);
  },
  getDetail: (id: number) =>
    apiRequest<{ member: User; transactions: BorrowTransaction[] }>(`/api/admin/members/${id}`),
  create: (payload: { fullName: string; email: string; password: string; membershipCode: string; phone?: string; department?: string }) =>
    apiRequest<User>('/api/admin/members', { method: 'POST', body: JSON.stringify(payload) }),
  update: (id: number, payload: { fullName: string; email: string; membershipCode: string; phone?: string; department?: string; status: string }) =>
    apiRequest<User>(`/api/admin/members/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  getOwnProfile: () => apiRequest<User>('/api/member/profile'),
  updateOwnProfile: (payload: { fullName: string; phone?: string; department?: string }) =>
    apiRequest<User>('/api/member/profile', { method: 'PUT', body: JSON.stringify(payload) }),
};

export const transactionApi = {
  listAdmin: (params: { q?: string; status?: string; page?: number; size?: number }) => {
    const qs = new URLSearchParams();
    if (params.q) qs.set('q', params.q);
    if (params.status) qs.set('status', params.status);
    if (params.page) qs.set('page', String(params.page));
    if (params.size) qs.set('size', String(params.size));
    return apiRequest<PagedResult<BorrowTransaction>>(`/api/admin/transactions?${qs.toString()}`);
  },
  listMember: (params: { status?: string; page?: number; size?: number }) => {
    const qs = new URLSearchParams();
    if (params.status) qs.set('status', params.status);
    if (params.page) qs.set('page', String(params.page));
    if (params.size) qs.set('size', String(params.size));
    return apiRequest<PagedResult<BorrowTransaction>>(`/api/member/transactions?${qs.toString()}`);
  },
  issue: (payload: { bookId: number; memberId: number; issueDate?: string; dueDate?: string; remarks?: string }) =>
    apiRequest<BorrowTransaction>('/api/admin/transactions/issue', { method: 'POST', body: JSON.stringify(payload) }),
  returnBook: (id: number, payload: { returnDate?: string; remarks?: string }) =>
    apiRequest<BorrowTransaction>(`/api/admin/transactions/${id}/return`, { method: 'POST', body: JSON.stringify(payload) }),
  memberBorrow: (bookId: number) =>
    apiRequest<BorrowTransaction>('/api/member/transactions/issue', { method: 'POST', body: JSON.stringify({ bookId }) }),
  memberReturn: (id: number) =>
    apiRequest<BorrowTransaction>(`/api/member/transactions/${id}/return`, { method: 'POST', body: JSON.stringify({}) }),
};

export const notificationApi = {
  listAdmin: () => apiRequest<{ items: NotificationItem[]; unreadCount: number }>('/api/admin/notifications'),
  listMember: () => apiRequest<{ items: NotificationItem[]; unreadCount: number }>('/api/member/notifications'),
  markReadAdmin: (id: number) => apiRequest<{ message: string }>(`/api/admin/notifications/${id}/read`, { method: 'PUT' }),
  markAllReadAdmin: () => apiRequest<{ message: string }>('/api/admin/notifications/read-all', { method: 'POST' }),
  markReadMember: (id: number) => apiRequest<{ message: string }>(`/api/member/notifications/${id}/read`, { method: 'PUT' }),
  markAllReadMember: () => apiRequest<{ message: string }>('/api/member/notifications/read-all', { method: 'POST' }),
};

export const reportApi = {
  adminDashboard: () =>
    apiRequest<{
      stats: DashboardStats;
      categories: Array<{ category: string; titleCount: number; totalCopies: number; availableCopies: number; issuedCopies: number }>;
      recentTransactions: BorrowTransaction[];
    }>('/api/admin/dashboard'),
  adminReports: (from?: string, to?: string) => {
    const qs = new URLSearchParams();
    if (from) qs.set('from', from);
    if (to) qs.set('to', to);
    return apiRequest<{
      stats: DashboardStats;
      inventoryByCategory: Array<{ category: string; titleCount: number; totalCopies: number; availableCopies: number; issuedCopies: number }>;
      mostBorrowedBooks: Array<{ bookId: number; isbn: string; title: string; author: string; category: string; borrowCount: number }>;
      periodTransactions: Array<{
        id: number;
        bookTitle: string;
        isbn: string;
        memberName: string;
        membershipCode?: string;
        issueDate: string;
        dueDate: string;
        returnDate?: string | null;
        status: string;
        fineAmount: number;
      }>;
      from: string;
      to: string;
    }>(`/api/admin/reports?${qs.toString()}`);
  },
  memberDashboard: () =>
    apiRequest<{
      profile: User;
      activeTransactions: BorrowTransaction[];
      overdueTransactions: BorrowTransaction[];
      totalHistoryCount: number;
      notifications: { items: NotificationItem[]; unreadCount: number };
    }>('/api/member/dashboard'),
};
