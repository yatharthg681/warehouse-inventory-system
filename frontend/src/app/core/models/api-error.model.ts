export interface ApiErrorResponse {
  timestamp?: string;
  status: number;
  error: string;
  message: string;
  fieldErrors: Record<string, string>;
}

export interface ParsedApiError {
  status: number;
  message: string;
  fieldErrors: Record<string, string>;
}
