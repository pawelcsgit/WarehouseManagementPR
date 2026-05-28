export interface IssueStockByBarcodeRequestDto {
  barcode: string;
  quantity: number;
  reason: string | null;
}
