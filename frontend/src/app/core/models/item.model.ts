export interface ItemRequest {
  itemCode: string;
  itemName: string;
  category?: string | null;
  unit: string;
  reorderLevel: number;
  active?: boolean;
}

export interface ItemResponse {
  itemId: number;
  itemCode: string;
  itemName: string;
  category: string | null;
  unit: string;
  reorderLevel: number;
  active: boolean;
}
