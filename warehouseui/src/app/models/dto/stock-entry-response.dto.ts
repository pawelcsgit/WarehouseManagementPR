import { BatchStatus } from './enums';

export interface StockEntryResponseDto {
  id: number;
  productId: number;
  productName: string;
  batchNo: string | null;
  quantityInitial: number;
  quantityCurrent: number;
  quantityReserved: number;
  quantityAvailable: number;
  expiryDate: string;
  receivedDate: string;
  supplier: string | null;
  supplierId: number | null;
  supplierName: string | null;
  locationId: number | null;
  locationCode: string | null;
  status: BatchStatus;
  purchasePrice: number;
  createdAt: string;
}