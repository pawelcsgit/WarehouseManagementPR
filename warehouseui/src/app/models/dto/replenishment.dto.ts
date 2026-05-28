import { PurchaseOrderResponseDto } from './purchase-order.dto';

export interface ReplenishmentSuggestionResponseDto {
  productId: number;
  productName: string;
  barcode: string;
  categoryCode: string;
  categoryName: string;
  minStockLevel: number;
  quantityCurrent: number;
  quantityReserved: number;
  quantityAvailable: number;
  suggestedQuantity: number;
  suggestedSupplierId: number | null;
  suggestedSupplierName: string | null;
  lastPurchasePrice: number | null;
}

export interface CreateReplenishmentPurchaseOrdersRequestDto {
  productIds?: number[] | null;
  supplierId?: number | null;
  expectedDate?: string | null;
}

export type ReplenishmentPurchaseOrdersResponseDto = PurchaseOrderResponseDto[];