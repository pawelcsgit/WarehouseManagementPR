export interface ReceiveStockRequestDto {
  productId: number;
  batchNo?: string | null;
  quantity: number;
  expiryDate: string;
  receivedDate?: string | null;
  supplier?: string | null;
  purchasePrice: number;
}
