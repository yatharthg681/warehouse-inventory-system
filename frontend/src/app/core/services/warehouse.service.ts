import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { WarehouseRequest, WarehouseResponse } from '../models/warehouse.model';
import { handleApiError } from './api-error.util';

@Injectable({
  providedIn: 'root'
})
export class WarehouseService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/warehouses`;

  getAll(search?: string): Observable<WarehouseResponse[]> {
    let params = new HttpParams();
    if (search && search.trim().length > 0) {
      params = params.set('search', search.trim());
    }
    return this.http.get<WarehouseResponse[]>(this.baseUrl, { params }).pipe(catchError(handleApiError));
  }

  getById(id: number): Observable<WarehouseResponse> {
    return this.http.get<WarehouseResponse>(`${this.baseUrl}/${id}`).pipe(catchError(handleApiError));
  }

  create(request: WarehouseRequest): Observable<WarehouseResponse> {
    return this.http.post<WarehouseResponse>(this.baseUrl, request).pipe(catchError(handleApiError));
  }

  update(id: number, request: WarehouseRequest): Observable<WarehouseResponse> {
    return this.http.put<WarehouseResponse>(`${this.baseUrl}/${id}`, request).pipe(catchError(handleApiError));
  }

  setActive(id: number, active: boolean): Observable<WarehouseResponse> {
    return this.http
      .patch<WarehouseResponse>(`${this.baseUrl}/${id}/active`, { active })
      .pipe(catchError(handleApiError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`).pipe(catchError(handleApiError));
  }
}
