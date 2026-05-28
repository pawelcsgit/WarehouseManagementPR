export interface IssueStockByBatchRequestDto {
  barcode: string;
  batchNo: string;
  quantity: number;
  reason: string | null;
}