export interface ApiErrorResponseDto {
  code: string;
  message: string;
  timestamp: string;
  details: Record<string, string>;
}
