export interface RecentMovement {
  movementType: string;
  movementNumber: string;
  movementDate: string;
  itemCode: string;
  itemName: string;
  unit: string;
  warehouseSummary: string;
  quantity: number;
  status: string;
}

export interface InventorySummary {
  totalItems: number;
  activeItems: number;
  totalWarehouses: number;
  activeWarehouses: number;
  lowStockCount: number;
  totalReceipts: number;
  totalIssues: number;
  totalTransfers: number;
  pendingTransfers: number;
  recentMovements: RecentMovement[];
}
