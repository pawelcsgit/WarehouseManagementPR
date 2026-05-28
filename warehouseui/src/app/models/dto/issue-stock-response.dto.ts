export interface IssueStockResponseDto {
  operationId: string;
  productId: number;
  requestedQuantity: number;
  issuedQuantity: number;
  remainingQuantity: number;
}
