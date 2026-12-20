export interface StockIssueRequest {
  issueNumber: string;
  itemId: number;
  warehouseId: number;
  issueDate: string;
  quantity: number;
  issuedTo: string;
  purpose?: string | null;
}

export interface StockIssueResponse {
  issueId: number;
  issueNumber: string;
  itemId: number;
  itemCode: string;
  itemName: string;
  unit: string;
  warehouseId: number;
  warehouseCode: string;
  warehouseName: string;
  issueDate: string;
  quantity: number;
  issuedTo: string;
  purpose: string | null;
}
