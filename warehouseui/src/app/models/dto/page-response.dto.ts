export interface SortMetadataDto {
  empty: boolean;
  sorted: boolean;
  unsorted: boolean;
}

export interface PageableMetadataDto {
  pageNumber: number;
  pageSize: number;
  offset: number;
  paged: boolean;
  unpaged: boolean;
  sort: SortMetadataDto;
}

export interface PageResponseDto<T> {
  content: T[];
  empty: boolean;
  first: boolean;
  last: boolean;
  number: number;
  numberOfElements: number;
  pageable: PageableMetadataDto | string;
  size: number;
  sort: SortMetadataDto;
  totalElements: number;
  totalPages: number;
}
