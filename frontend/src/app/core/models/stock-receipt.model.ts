export interface StockReceiptRequest {
  receiptNumber: string;
  itemId: number;
  warehouseId: number;
  receiptDate: string;
  quantity: number;
  referenceNumber?: string | null;
  remarks?: string | null;
}

export interface StockReceiptResponse {
  receiptId: number;
  receiptNumber: string;
  itemId: number;
  itemCode: string;
  itemName: string;
  unit: string;
  warehouseId: number;
  warehouseCode: string;
  warehouseName: string;
  receiptDate: string;
  quantity: number;
  referenceNumber: string | null;
  remarks: string | null;
}
