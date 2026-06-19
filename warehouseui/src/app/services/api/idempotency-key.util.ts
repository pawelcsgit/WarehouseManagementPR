import { HttpHeaders } from '@angular/common/http';

export function createIdempotencyKey(): string {
  if (globalThis.crypto?.randomUUID) {
    return globalThis.crypto.randomUUID();
  }

  return `${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

export function idempotencyHeaders(idempotencyKey: string = createIdempotencyKey()): { headers: HttpHeaders } {
  return {
    headers: new HttpHeaders({ 'Idempotency-Key': idempotencyKey })
  };
}
