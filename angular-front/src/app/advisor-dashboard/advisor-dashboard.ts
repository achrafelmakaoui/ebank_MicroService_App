import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CreditService } from '../services/credit';
import { CreditDashboard } from '../model/credit.model';

type Preset = 'today' | '7d' | '30d' | 'all' | 'custom';

@Component({
  selector: 'app-advisor-dashboard',
  imports: [DecimalPipe, FormsModule, RouterLink],
  templateUrl: './advisor-dashboard.html',
  styleUrl: './advisor-dashboard.css',
})
export class AdvisorDashboard implements OnInit {
  private creditService = inject(CreditService);

  protected readonly presets: { value: Preset; label: string }[] = [
    { value: 'today', label: 'Today' },
    { value: '7d', label: 'Last 7 days' },
    { value: '30d', label: 'Last 30 days' },
    { value: 'all', label: 'All time' },
    { value: 'custom', label: 'Custom' },
  ];

  protected preset = signal<Preset>('30d');
  protected from = signal<string | null>(null);
  protected to = signal<string | null>(null);
  protected dashboard = signal<CreditDashboard | null>(null);
  protected errorMessage = signal<string | null>(null);

  protected decided = computed(() => {
    const d = this.dashboard();
    return d ? d.accepted + d.rejected : 0;
  });

  protected acceptanceRate = computed(() => {
    const d = this.dashboard();
    return d && this.decided() > 0 ? d.accepted / this.decided() : null;
  });

  protected segments = computed(() => {
    const d = this.dashboard();
    if (!d || d.total === 0) return [];
    return [
      { label: 'Pending', count: d.pending, css: 'bg-warning' },
      { label: 'Accepted', count: d.accepted, css: 'bg-success' },
      { label: 'Rejected', count: d.rejected, css: 'bg-danger' },
    ]
      .filter(s => s.count > 0)
      .map(s => ({ ...s, percent: (s.count / d.total) * 100 }));
  });

  ngOnInit() {
    this.selectPreset('30d');
  }

  selectPreset(preset: Preset) {
    this.preset.set(preset);
    if (preset === 'custom') {
      return;
    }
    const today = new Date();
    const daysBack = { today: 0, '7d': 6, '30d': 29 }[preset as 'today' | '7d' | '30d'];
    if (preset === 'all') {
      this.from.set(null);
      this.to.set(null);
    } else {
      const start = new Date(today);
      start.setDate(today.getDate() - daysBack);
      this.from.set(this.toIsoDate(start));
      this.to.set(this.toIsoDate(today));
    }
    this.load();
  }

  applyCustom() {
    const from = this.from();
    const to = this.to();
    if (from && to && from > to) {
      this.errorMessage.set('The start date must be before the end date.');
      return;
    }
    this.load();
  }

  load() {
    this.errorMessage.set(null);
    this.creditService.getDashboard(this.from(), this.to()).subscribe({
      next: dashboard => this.dashboard.set(dashboard),
      error: (err: HttpErrorResponse) => this.errorMessage.set(
        err.status === 400 && err.error?.error ? err.error.error : 'Could not load the dashboard, please try again later.'),
    });
  }

  protected formatDuration(seconds: number | null): string {
    if (seconds === null) return '—';
    if (seconds < 60) return `${Math.round(seconds)} s`;
    const minutes = Math.floor(seconds / 60);
    if (minutes < 60) return `${minutes} min ${Math.round(seconds % 60)} s`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `${hours} h ${minutes % 60} min`;
    return `${Math.floor(hours / 24)} d ${hours % 24} h`;
  }

  private toIsoDate(date: Date): string {
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${date.getFullYear()}-${month}-${day}`;
  }
}
