import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { StockReceiptRequest, StockReceiptResponse } from '../models/stock-receipt.model';
import { handleApiError } from './api-error.util';

@Injectable({
  providedIn: 'root'
})
export class StockReceiptService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/stock-receipts`;

  getAll(): Observable<StockReceiptResponse[]> {
    return this.http.get<StockReceiptResponse[]>(this.baseUrl).pipe(catchError(handleApiError));
  }

  getById(id: number): Observable<StockReceiptResponse> {
    return this.http.get<StockReceiptResponse>(`${this.baseUrl}/${id}`).pipe(catchError(handleApiError));
  }

  create(request: StockReceiptRequest): Observable<StockReceiptResponse> {
    return this.http.post<StockReceiptResponse>(this.baseUrl, request).pipe(catchError(handleApiError));
  }

  update(id: number, request: StockReceiptRequest): Observable<StockReceiptResponse> {
    return this.http.put<StockReceiptResponse>(`${this.baseUrl}/${id}`, request).pipe(catchError(handleApiError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`).pipe(catchError(handleApiError));
  }
}
