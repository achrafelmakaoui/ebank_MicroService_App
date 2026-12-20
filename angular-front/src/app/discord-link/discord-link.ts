import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { EMPTY, catchError, exhaustMap, filter, interval } from 'rxjs';
import { DiscordService } from '../services/discord';
import { DiscordLinkCode, DiscordLinkStatus } from '../model/discord.model';

@Component({
  selector: 'app-discord-link',
  imports: [DatePipe, RouterLink],
  templateUrl: './discord-link.html',
  styleUrl: './discord-link.css',
})
export class DiscordLink implements OnInit {
  private discordService = inject(DiscordService);
  private destroyRef = inject(DestroyRef);

  protected status = signal<DiscordLinkStatus | null>(null);
  protected linkCode = signal<DiscordLinkCode | null>(null);
  protected errorMessage = signal<string | null>(null);
  protected copied = signal(false);
  protected confirmingUnlink = signal(false);
  private now = signal(Date.now());

  protected command = computed(() => `!link ${this.linkCode()?.code ?? ''}`);
  protected secondsLeft = computed(() => {
    const code = this.linkCode();
    return code ? Math.max(0, Math.ceil((Date.parse(code.expiresAt) - this.now()) / 1000)) : 0;
  });
  protected timeLeft = computed(() => {
    const s = this.secondsLeft();
    return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
  });

  ngOnInit() {
    this.load();
    interval(1000).pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.now.set(Date.now()));
    // while a code is shown, check if the bot has received it
    interval(3000).pipe(
      filter(() => this.linkCode() !== null && this.secondsLeft() > 0),
      exhaustMap(() => this.discordService.getStatus(true).pipe(catchError(() => EMPTY))),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(status => this.show(status));
  }

  load() {
    this.errorMessage.set(null);
    this.discordService.getStatus().subscribe({
      next: status => this.show(status),
      error: () => this.errorMessage.set('Could not load your Discord link, please try again later.'),
    });
  }

  createCode() {
    this.errorMessage.set(null);
    this.copied.set(false);
    this.discordService.createCode().subscribe({
      next: code => {
        this.now.set(Date.now());
        this.linkCode.set(code);
      },
      error: err => err.status === 409
        ? this.load()
        : this.errorMessage.set('Could not create a code, please try again later.'),
    });
  }

  async copy() {
    await navigator.clipboard.writeText(this.command());
    this.copied.set(true);
  }

  unlink() {
    this.errorMessage.set(null);
    this.discordService.unlink().subscribe({
      next: () => this.show({ linked: false }),
      error: () => this.errorMessage.set('Could not unlink your Discord account, please try again later.'),
    });
  }

  private show(status: DiscordLinkStatus) {
    this.status.set(status);
    this.confirmingUnlink.set(false);
    if (status.linked) {
      this.linkCode.set(null);
    }
  }
}
