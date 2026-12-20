import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { StockTransferRequest, StockTransferResponse } from '../models/stock-transfer.model';
import { handleApiError } from './api-error.util';

@Injectable({
  providedIn: 'root'
})
export class StockTransferService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/stock-transfers`;

  getAll(): Observable<StockTransferResponse[]> {
    return this.http.get<StockTransferResponse[]>(this.baseUrl).pipe(catchError(handleApiError));
  }

  getById(id: number): Observable<StockTransferResponse> {
    return this.http.get<StockTransferResponse>(`${this.baseUrl}/${id}`).pipe(catchError(handleApiError));
  }

  create(request: StockTransferRequest): Observable<StockTransferResponse> {
    return this.http.post<StockTransferResponse>(this.baseUrl, request).pipe(catchError(handleApiError));
  }

  update(id: number, request: StockTransferRequest): Observable<StockTransferResponse> {
    return this.http.put<StockTransferResponse>(`${this.baseUrl}/${id}`, request).pipe(catchError(handleApiError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`).pipe(catchError(handleApiError));
  }
}
