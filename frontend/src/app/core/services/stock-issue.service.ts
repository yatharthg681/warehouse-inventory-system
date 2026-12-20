import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { StockIssueRequest, StockIssueResponse } from '../models/stock-issue.model';
import { handleApiError } from './api-error.util';

@Injectable({
  providedIn: 'root'
})
export class StockIssueService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/stock-issues`;

  getAll(): Observable<StockIssueResponse[]> {
    return this.http.get<StockIssueResponse[]>(this.baseUrl).pipe(catchError(handleApiError));
  }

  getById(id: number): Observable<StockIssueResponse> {
    return this.http.get<StockIssueResponse>(`${this.baseUrl}/${id}`).pipe(catchError(handleApiError));
  }

  create(request: StockIssueRequest): Observable<StockIssueResponse> {
    return this.http.post<StockIssueResponse>(this.baseUrl, request).pipe(catchError(handleApiError));
  }

  update(id: number, request: StockIssueRequest): Observable<StockIssueResponse> {
    return this.http.put<StockIssueResponse>(`${this.baseUrl}/${id}`, request).pipe(catchError(handleApiError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`).pipe(catchError(handleApiError));
  }
}
