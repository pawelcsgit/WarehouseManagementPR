export interface ReceiveStockByBarcodeRequestDto {
  barcode: string;
  batchNo: string | null;
  quantity: number;
  expiryDate: string;
  receivedDate: string | null;
  supplier: string | null;
  purchasePrice: number;
}
