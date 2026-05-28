import { WarehouseDocumentStatus, WarehouseDocumentType } from './enums';

export interface CreateWarehouseDocumentItemRequestDto {
  productId?: number | null;
  barcode?: string | null;
  stockEntryId?: number | null;
  batchNo?: string | null;
  quantity: number;
  expiryDate?: string | null;
  purchasePrice?: number | null;
  sourceLocationId?: number | null;
  targetLocationId?: number | null;
}

export interface CreateWarehouseDocumentRequestDto {
  type: WarehouseDocumentType;
  counterparty?: string | null;
  sourceLocationId?: number | null;
  targetLocationId?: number | null;
  notes?: string | null;
  items: CreateWarehouseDocumentItemRequestDto[];
}

export interface WarehouseDocumentItemResponseDto {
  id: number;
  productId: number;
  productName: string;
  barcode: string | null;
  stockEntryId: number | null;
  batchNo: string | null;
  quantity: number;
  expiryDate: string | null;
  purchasePrice: number | null;
  sourceLocationId: number | null;
  sourceLocationCode: string | null;
  targetLocationId: number | null;
  targetLocationCode: string | null;
}

export interface WarehouseDocumentResponseDto {
  id: number;
  documentNo: string;
  type: WarehouseDocumentType;
  status: WarehouseDocumentStatus;
  issuedAt: string;
  completedAt: string | null;
  counterparty: string | null;
  sourceLocationId: number | null;
  sourceLocationCode: string | null;
  targetLocationId: number | null;
  targetLocationCode: string | null;
  notes: string | null;
  items: WarehouseDocumentItemResponseDto[];
  createdAt: string | null;
}