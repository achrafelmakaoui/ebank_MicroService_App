import { Service, computed, signal } from '@angular/core';

@Service()
export class LoadingService {
  private pending = signal(0);
  public readonly isLoading = computed(() => this.pending() > 0);

  public setLoading(value: boolean) {
    this.pending.update(n => (value ? n + 1 : Math.max(0, n - 1)));
  }
}
