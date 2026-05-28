import { PurchaseOrderStatus } from './enums';

export interface CreatePurchaseOrderItemRequestDto {
  productId: number;
  quantity: number;
  unitPrice?: number | null;
}

export interface CreatePurchaseOrderRequestDto {
  supplierId: number;
  expectedDate?: string | null;
  items: CreatePurchaseOrderItemRequestDto[];
}

export interface ReceivePurchaseOrderItemRequestDto {
  quantity: number;
  batchNo?: string | null;
  expiryDate: string;
  receivedDate?: string | null;
  purchasePrice: number;
}

export interface PurchaseOrderItemResponseDto {
  id: number;
  productId: number;
  productName: string;
  orderedQuantity: number;
  receivedQuantity: number;
  unitPrice: number | null;
}

export interface PurchaseOrderResponseDto {
  id: number;
  orderNo: string;
  supplierId: number;
  supplierName: string;
  status: PurchaseOrderStatus;
  expectedDate: string | null;
  items: PurchaseOrderItemResponseDto[];
  createdAt: string | null;
}