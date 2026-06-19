export type DeliveryStatus = 'REGISTERED' | 'RECEIVED' | 'CANCELLED';

export interface CreateDeliveryItemRequestDto {
  productName: string;
  barcode?: string | null;
  batchNo: string;
  quantity: number;
  expiryDate?: string | null;
  purchasePrice?: number | null;
}

export interface CreateDeliveryRequestDto {
  deliveryNo?: string | null;
  externalDocumentNo?: string | null;
  supplierId?: number | null;
  supplierName?: string | null;
  supplierTaxId?: string | null;
  supplierEmail?: string | null;
  supplierPhone?: string | null;
  receivedDate?: string | null;
  notes?: string | null;
  items: CreateDeliveryItemRequestDto[];
}

export interface DeliveryItemResponseDto {
  id: number;
  productId: number | null;
  productName: string;
  barcode: string | null;
  batchNo: string;
  quantity: number;
  expiryDate: string | null;
  purchasePrice: number | null;
}

export interface DeliveryResponseDto {
  id: number;
  deliveryNo: string;
  externalDocumentNo: string | null;
  supplierId: number | null;
  supplierName: string;
  supplierTaxId: string | null;
  supplierEmail: string | null;
  supplierPhone: string | null;
  receivedDate: string;
  status: DeliveryStatus;
  notes: string | null;
  items: DeliveryItemResponseDto[];
  createdAt: string | null;
}
