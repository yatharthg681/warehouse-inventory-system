import { HttpErrorResponse } from '@angular/common/http';
import { throwError } from 'rxjs';
import { ApiErrorResponse, ParsedApiError } from '../models/api-error.model';

export function parseHttpError(error: unknown): ParsedApiError {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return {
        status: 0,
        message: 'Unable to reach the backend server at http://localhost:8080. Please check that Spring Boot is running.',
        fieldErrors: {}
      };
    }

    const body = error.error as Partial<ApiErrorResponse> | string | null;
    if (body && typeof body === 'object') {
      const fieldErrors = body.fieldErrors && typeof body.fieldErrors === 'object' && !Array.isArray(body.fieldErrors)
        ? Object.fromEntries(Object.entries(body.fieldErrors).filter((entry): entry is [string, string] => typeof entry[1] === 'string'))
        : {};
      const message = typeof body.message === 'string' && body.message.trim().length > 0
        ? body.message
        : defaultMessageForStatus(error.status);
      return {
        status: body.status ?? error.status,
        message,
        fieldErrors
      };
    }

    if (typeof body === 'string' && body.trim().length > 0) {
      return {
        status: error.status,
        message: body,
        fieldErrors: {}
      };
    }

    return {
      status: error.status,
      message: defaultMessageForStatus(error.status),
      fieldErrors: {}
    };
  }

  if (isParsedApiError(error)) {
    return error;
  }

  return {
    status: 500,
    message: 'An unexpected error occurred.',
    fieldErrors: {}
  };
}

export function handleApiError(error: unknown) {
  return throwError(() => parseHttpError(error));
}

function isParsedApiError(value: unknown): value is ParsedApiError {
  return Boolean(
    value &&
    typeof value === 'object' &&
    'message' in value &&
    'fieldErrors' in value &&
    'status' in value
  );
}

function defaultMessageForStatus(status: number): string {
  switch (status) {
    case 400:
      return 'Validation failed. Please review the entered values.';
    case 404:
      return 'The requested record was not found.';
    case 409:
      return 'The request conflicts with an existing record or stock movement.';
    case 500:
      return 'A server error occurred while processing your request.';
    default:
      return `Request failed with status ${status}.`;
  }
}
