export interface WarehouseRequest {
  warehouseCode: string;
  warehouseName: string;
  address?: string | null;
  city?: string | null;
  contactPerson?: string | null;
  active?: boolean;
}

export interface WarehouseResponse {
  warehouseId: number;
  warehouseCode: string;
  warehouseName: string;
  address: string | null;
  city: string | null;
  contactPerson: string | null;
  active: boolean;
}
