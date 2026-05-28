import { CustomerReturnQuality } from './enums';

export interface CreateCustomerReturnRequestDto {
  orderId?: number | null;
  productId: number;
  stockEntryId?: number | null;
  quantity: number;
  quality: CustomerReturnQuality;
  batchNo?: string | null;
  expiryDate?: string | null;
  purchasePrice?: number | null;
  reason?: string | null;
}

export interface CustomerReturnResponseDto {
  id: number;
  returnNo: string;
  orderId: number | null;
  orderNo: string | null;
  productId: number;
  productName: string;
  stockEntryId: number | null;
  quantity: number;
  quality: CustomerReturnQuality;
  reason: string | null;
  returnedAt: string;
}