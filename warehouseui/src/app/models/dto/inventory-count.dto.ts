import { InventoryCountStatus } from './enums';

export interface CreateInventoryCountRequestDto {
  stockEntryIds: number[];
}

export interface CountInventoryItemRequestDto {
  countedQuantity: number;
}

export interface InventoryCountItemResponseDto {
  id: number;
  stockEntryId: number;
  productName: string;
  batchNo: string | null;
  systemQuantity: number;
  countedQuantity: number | null;
  difference: number | null;
}

export interface InventoryCountResponseDto {
  id: number;
  countNo: string;
  status: InventoryCountStatus;
  countedAt: string | null;
  approvedAt: string | null;
  items: InventoryCountItemResponseDto[];
}