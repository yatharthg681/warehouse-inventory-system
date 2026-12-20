import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ItemRequest, ItemResponse } from '../models/item.model';
import { handleApiError } from './api-error.util';

@Injectable({
  providedIn: 'root'
})
export class ItemService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/items`;

  getAll(search?: string): Observable<ItemResponse[]> {
    let params = new HttpParams();
    if (search && search.trim().length > 0) {
      params = params.set('search', search.trim());
    }
    return this.http.get<ItemResponse[]>(this.baseUrl, { params }).pipe(catchError(handleApiError));
  }

  getById(id: number): Observable<ItemResponse> {
    return this.http.get<ItemResponse>(`${this.baseUrl}/${id}`).pipe(catchError(handleApiError));
  }

  create(request: ItemRequest): Observable<ItemResponse> {
    return this.http.post<ItemResponse>(this.baseUrl, request).pipe(catchError(handleApiError));
  }

  update(id: number, request: ItemRequest): Observable<ItemResponse> {
    return this.http.put<ItemResponse>(`${this.baseUrl}/${id}`, request).pipe(catchError(handleApiError));
  }

  setActive(id: number, active: boolean): Observable<ItemResponse> {
    return this.http
      .patch<ItemResponse>(`${this.baseUrl}/${id}/active`, { active })
      .pipe(catchError(handleApiError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`).pipe(catchError(handleApiError));
  }
}
