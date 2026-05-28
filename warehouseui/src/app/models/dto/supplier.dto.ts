export interface CreateSupplierRequestDto {
  name: string;
  taxId?: string | null;
  email?: string | null;
  phone?: string | null;
  active?: boolean | null;
}

export interface SupplierResponseDto {
  id: number;
  name: string;
  taxId: string | null;
  email: string | null;
  phone: string | null;
  active: boolean;
  createdAt: string | null;
}