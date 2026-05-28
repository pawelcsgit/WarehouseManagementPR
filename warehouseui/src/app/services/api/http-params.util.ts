import { HttpParams } from '@angular/common/http';

type Primitive = string | number | boolean;
type QueryValue = Primitive | Primitive[] | null | undefined;

function isPrimitive(value: unknown): value is Primitive {
  const type = typeof value;
  return type === 'string' || type === 'number' || type === 'boolean';
}

export function buildHttpParams<T extends object>(params?: T): HttpParams {
  let httpParams = new HttpParams();

  if (!params) {
    return httpParams;
  }

  const rawParams = params as Record<string, unknown>;

  for (const [key, rawValue] of Object.entries(rawParams)) {
    if (rawValue === null || rawValue === undefined) {
      continue;
    }

    if (Array.isArray(rawValue)) {
      for (const value of rawValue) {
        if (isPrimitive(value)) {
          httpParams = httpParams.append(key, String(value));
        }
      }
      continue;
    }

    if (isPrimitive(rawValue)) {
      httpParams = httpParams.set(key, String(rawValue));
    }
  }

  return httpParams;
}
