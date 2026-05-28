export type CustomerOrderStatus = 'NEW' | 'RESERVED' | 'READY_FOR_PICKUP' | 'COMPLETED' | 'CANCELLED';

export interface CreateCustomerOrderItemRequestDto {
  productId: number;
  quantity: number;
}

export interface CreateCustomerOrderRequestDto {
  customerName: string;
  items: CreateCustomerOrderItemRequestDto[];
}

export interface CustomerOrderItemResponseDto {
  id: number;
  productId: number;
  productName: string;
  requestedQuantity: number;
  reservedQuantity: number;
  issuedQuantity: number;
}

export interface CustomerOrderStatusHistoryResponseDto {
  oldStatus: CustomerOrderStatus | null;
  newStatus: CustomerOrderStatus;
  changedAt: string;
  changedBy: string | null;
}

export interface CustomerOrderResponseDto {
  id: number;
  orderNo: string;
  customerName: string;
  status: CustomerOrderStatus;
  items: CustomerOrderItemResponseDto[];
  statusHistory: CustomerOrderStatusHistoryResponseDto[];
  createdAt: string;
  createdBy: string | null;
  updatedAt: string | null;
  updatedBy: string | null;
}
