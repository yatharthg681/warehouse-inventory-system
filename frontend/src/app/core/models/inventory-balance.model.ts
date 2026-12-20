export interface InventoryBalance {
  itemId: number;
  itemCode: string;
  itemName: string;
  unit: string;
  reorderLevel: number;
  warehouseId: number;
  warehouseName: string;
  currentStock: number;
  lowStock: boolean;
}
