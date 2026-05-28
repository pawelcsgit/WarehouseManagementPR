export interface WasteRiskResponseDto {
  stockEntryId: number;
  productId: number;
  productName: string;
  expiryDate: string;
  quantityCurrent: number;
  estimatedLoss: number;
}
