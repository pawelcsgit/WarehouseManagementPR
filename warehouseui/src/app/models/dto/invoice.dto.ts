import { InvoiceStatus, PaymentMethod } from './enums';

export interface InvoiceItemResponseDto {
  id: number;
  productName: string;
  quantity: number;
  unitPriceNet: number;
  vatRate: number;
  lineNet: number;
  lineVat: number;
  lineGross: number;
}

export interface PaymentResponseDto {
  id: number;
  paymentDate: string;
  amount: number;
  method: PaymentMethod;
  reference: string | null;
}

export interface CreatePaymentRequestDto {
  paymentDate: string;
  amount: number;
  method: PaymentMethod;
  reference?: string | null;
}

export interface InvoiceResponseDto {
  id: number;
  invoiceNo: string;
  orderId: number | null;
  orderNo: string | null;
  supplierId: number | null;
  supplierName: string | null;
  status: InvoiceStatus;
  sourceOrderNo: string | null;
  issueDate: string;
  dueDate: string | null;
  sellerName: string;
  sellerTaxId: string | null;
  buyerName: string;
  buyerTaxId: string | null;
  totalNet: number;
  totalVat: number;
  totalGross: number;
  paidAmount: number;
  outstandingAmount: number;
  sourceFilename: string | null;
  items: InvoiceItemResponseDto[];
  payments: PaymentResponseDto[];
  createdAt: string;
  createdBy: string | null;
  updatedAt: string | null;
  updatedBy: string | null;
}

export interface InvoiceImportResultResponseDto {
  imported: number;
  skipped: number;
  rowsRead: number;
}