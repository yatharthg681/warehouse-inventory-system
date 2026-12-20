export type TransferStatus = 'PENDING' | 'COMPLETED' | 'CANCELLED';

export interface StockTransferRequest {
  transferNumber: string;
  itemId: number;
  fromWarehouseId: number;
  toWarehouseId: number;
  transferDate: string;
  quantity: number;
  status: TransferStatus;
}

export interface StockTransferResponse {
  transferId: number;
  transferNumber: string;
  itemId: number;
  itemCode: string;
  itemName: string;
  unit: string;
  fromWarehouseId: number;
  fromWarehouseCode: string;
  fromWarehouseName: string;
  toWarehouseId: number;
  toWarehouseCode: string;
  toWarehouseName: string;
  transferDate: string;
  quantity: number;
  status: TransferStatus;
}
