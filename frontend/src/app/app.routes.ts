import { Routes } from '@angular/router';
import { DashboardComponent } from './features/dashboard/dashboard.component';
import { IssuesComponent } from './features/issues/issues.component';
import { ItemsComponent } from './features/items/items.component';
import { ReceiptsComponent } from './features/receipts/receipts.component';
import { TransfersComponent } from './features/transfers/transfers.component';
import { WarehousesComponent } from './features/warehouses/warehouses.component';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  { path: 'dashboard', component: DashboardComponent, title: 'Dashboard | Warehouse Inventory' },
  { path: 'items', component: ItemsComponent, title: 'Items | Warehouse Inventory' },
  { path: 'warehouses', component: WarehousesComponent, title: 'Warehouses | Warehouse Inventory' },
  { path: 'receipts', component: ReceiptsComponent, title: 'Stock Receipts | Warehouse Inventory' },
  { path: 'issues', component: IssuesComponent, title: 'Stock Issues | Warehouse Inventory' },
  { path: 'transfers', component: TransfersComponent, title: 'Stock Transfers | Warehouse Inventory' },
  { path: '**', redirectTo: 'dashboard' }
];
