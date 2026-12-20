import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { InventoryBalance } from '../models/inventory-balance.model';
import { InventorySummary } from '../models/inventory-summary.model';
import { handleApiError } from './api-error.util';

@Injectable({
  providedIn: 'root'
})
export class InventoryService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/inventory`;

  getBalances(filters?: {
    warehouseId?: number | null;
    itemId?: number | null;
    lowStockOnly?: boolean;
  }): Observable<InventoryBalance[]> {
    let params = new HttpParams();
    if (filters?.warehouseId !== undefined && filters.warehouseId !== null) {
      params = params.set('warehouseId', filters.warehouseId.toString());
    }
    if (filters?.itemId !== undefined && filters.itemId !== null) {
      params = params.set('itemId', filters.itemId.toString());
    }
    if (filters?.lowStockOnly !== undefined) {
      params = params.set('lowStockOnly', String(filters.lowStockOnly));
    }
    return this.http
      .get<InventoryBalance[]>(`${this.baseUrl}/balances`, { params })
      .pipe(catchError(handleApiError));
  }

  getSummary(): Observable<InventorySummary> {
    return this.http.get<InventorySummary>(`${this.baseUrl}/summary`).pipe(catchError(handleApiError));
  }
}
