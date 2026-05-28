export interface IssueStockRequestDto {
  productId: number;
  quantity: number;
  reason?: string | null;
}
