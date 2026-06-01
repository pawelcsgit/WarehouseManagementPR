import { Injectable, computed, signal } from '@angular/core';

import { ProductResponseDto } from '../models/dto';

export interface CartItem {
  product: ProductResponseDto;
  quantity: number;
}

@Injectable({ providedIn: 'root' })
export class CartService {
  private readonly itemsSignal = signal<CartItem[]>([]);

  readonly items = this.itemsSignal.asReadonly();
  readonly count = computed(() => this.itemsSignal().reduce((sum, item) => sum + item.quantity, 0));
  readonly isEmpty = computed(() => this.itemsSignal().length === 0);

  add(product: ProductResponseDto, quantity = 1): void {
    const safeQuantity = Math.max(1, Math.floor(quantity));
    const available = Math.max(0, product.quantityAvailable ?? 0);
    if (available <= 0) {
      return;
    }

    this.itemsSignal.update((items) => {
      const existing = items.find((item) => item.product.id === product.id);
      if (!existing) {
        return [...items, { product, quantity: Math.min(safeQuantity, available) }];
      }

      return items.map((item) => item.product.id === product.id
        ? { ...item, quantity: Math.min(item.quantity + safeQuantity, available) }
        : item
      );
    });
  }

  updateQuantity(productId: number, quantity: number): void {
    const safeQuantity = Math.max(0, Math.floor(quantity));
    this.itemsSignal.update((items) => items
      .map((item) => item.product.id === productId
        ? { ...item, quantity: Math.min(safeQuantity, Math.max(0, item.product.quantityAvailable ?? 0)) }
        : item
      )
      .filter((item) => item.quantity > 0)
    );
  }

  remove(productId: number): void {
    this.itemsSignal.update((items) => items.filter((item) => item.product.id !== productId));
  }

  clear(): void {
    this.itemsSignal.set([]);
  }
}
