import { Component, DestroyRef, ElementRef, afterRenderEffect, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpClient, HttpDownloadProgressEvent, HttpEventType, HttpParams, HttpResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { filter, map } from 'rxjs';
import { MarkdownComponent, provideMarkdown } from 'ngx-markdown';
import { AuthService } from '../auth/auth';
import { GATEWAY_URL } from '../config';
import { LoadingService } from '../services/loading';

interface ChatMessage {
  from: 'user' | 'bot';
  text: string;
  failed?: boolean;
}

@Component({
  imports: [FormsModule, MarkdownComponent],
  providers: [provideMarkdown()],
  selector: 'app-bot-ui',
  styleUrl: './bot-ui.css',
  templateUrl: './bot-ui.html',
})
export class BotUi {
  private http = inject(HttpClient);
  private destroyRef = inject(DestroyRef);
  protected loadService = inject(LoadingService);
  protected isAdvisor = inject(AuthService).hasRole('CONSEILLER');

  protected suggestions = this.isAdvisor
    ? ['List all customers', 'Show the accounts of customer 2', 'Which account has the highest balance?']
    : ['What is my total balance?', 'List my accounts', 'Which email is on my profile?'];

  protected query = signal('');
  protected messages = signal<ChatMessage[]>([]);
  // one id per conversation, so the bot remembers what was said before
  private conversationId = crypto.randomUUID();

  private list = viewChild<ElementRef<HTMLElement>>('list');
  // false while the user is reading older messages
  private followAnswer = true;

  constructor() {
    afterRenderEffect(() => {
      this.messages();
      this.scrollToEnd();
    });
  }

  protected send(text = this.query()) {
    const query = text.trim();
    if (!query || this.loadService.isLoading()) return;
    this.query.set('');
    this.followAnswer = true;
    this.messages.update(list => [...list, { from: 'user', text: query }, { from: 'bot', text: '' }]);

    this.http
      .get(`${GATEWAY_URL}/EBANK-BOT/chatStream`, {
        params: new HttpParams().set('query', query).set('conversationId', this.conversationId),
        responseType: 'text',
        observe: 'events',
        reportProgress: true,
      })
      .pipe(
        filter(e => e.type === HttpEventType.DownloadProgress || e.type === HttpEventType.Response),
        // both hold the whole answer received so far, not only the new part
        map(e => e.type === HttpEventType.DownloadProgress
          ? (e as HttpDownloadProgressEvent).partialText ?? ''
          : (e as HttpResponse<string>).body ?? ''),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: answer => this.updateAnswer({ text: answer }),
        error: () => this.updateAnswer({ failed: true }),
        complete: () => {
          if (!this.messages().at(-1)?.text) this.updateAnswer({ failed: true });
        },
      });
  }

  protected newConversation() {
    this.conversationId = crypto.randomUUID();
    this.messages.set([]);
  }

  protected onScroll(list: HTMLElement) {
    this.followAnswer = list.scrollHeight - list.scrollTop - list.clientHeight < 40;
  }

  protected scrollToEnd() {
    const list = this.list()?.nativeElement;
    if (list && this.followAnswer) list.scrollTop = list.scrollHeight;
  }

  private updateAnswer(change: Partial<ChatMessage>) {
    this.messages.update(list => [...list.slice(0, -1), { ...list[list.length - 1], ...change }]);
  }
}
