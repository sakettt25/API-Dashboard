export interface AuthResponse {
  token: string;
  type: string;
  id: number;
  username: string;
  email: string;
  roles: string[];
}

export interface LoginRequest {
  email?: string | null;
  password?: string | null;
}

export interface RegisterRequest {
  name?: string | null;
  email?: string | null;
  password?: string | null;
}

export interface VerifyOtpRequest {
  email: string;
  otp: string;
}

export interface ApiResponse {
  id: number;
  name: string;
  url: string;
  method: string;
  expectedStatus: number;
  timeoutSeconds: number;
  intervalMinutes: number;
  active: boolean;
  currentStatus: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateApiRequest {
  name: string;
  url: string;
  method: string;
  expectedStatus: number;
  timeoutSeconds: number;
  intervalMinutes: number;
}

export interface UpdateApiRequest {
  name: string;
  url: string;
  method: string;
  expectedStatus: number;
  timeoutSeconds: number;
  intervalMinutes: number;
}

export interface ApiStatusResponse {
  id: number;
  name: string;
  url: string;
  currentStatus: string;
  active: boolean;
  uptimePercentage: number;
  totalChecks: number;
  successfulChecks: number;
  averageResponseTime: number;
}

export interface HistoryResponse {
  id: number;
  apiId: number;
  statusCode: number | null;
  responseTime: number | null;
  success: boolean;
  errorMessage: string | null;
  checkedAt: string;
}

export interface NotificationResponse {
  id: number;
  message: string;
  read: boolean;
  createdAt: string;
}
