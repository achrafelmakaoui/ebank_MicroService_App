import { Component, inject } from '@angular/core';
import { HttpClient, HttpDownloadProgressEvent, HttpEventType, HttpParams, HttpResponse } from '@angular/common/http';
import { AsyncPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, filter, map, Observable, of } from 'rxjs';
import { LoadingService } from '../services/loading';
import { AuthService } from '../auth/auth';
import { MarkdownComponent } from 'ngx-markdown';

const BOT_URL = 'http://localhost:9999/EBANK-BOT';

@Component({
  imports: [FormsModule, AsyncPipe, MarkdownComponent],
  selector: 'app-bot-ui',
  styleUrl: './bot-ui.css',
  templateUrl: './bot-ui.html',
})
export class BotUi {
  private http = inject(HttpClient);
  public loadService = inject(LoadingService);
  protected auth = inject(AuthService);

  query = '';
  response$?: Observable<string>;
  // one id per page visit so the bot remembers the conversation
  private conversationId = crypto.randomUUID();

  private params(query: string) {
    return new HttpParams().set('query', query).set('conversationId', this.conversationId);
  }

  askAgent() {
    const query = this.query.trim();
    if (!query) return;
    this.response$ = this.http
      .get(`${BOT_URL}/chat`, { params: this.params(query), responseType: 'text' })
      .pipe(catchError(err => of(`Error: ${err.message}`)));
  }


  askAgentStream() {
    const query = this.query.trim();
    if (!query) return;
    this.response$ = this.http
      .get(`${BOT_URL}/chatStream`, {
        params: this.params(query),
        responseType: 'text',
        observe: 'events',
        reportProgress: true,
      })
      .pipe(
        filter(e => e.type === HttpEventType.DownloadProgress || e.type === HttpEventType.Response),
        map(e => e.type === HttpEventType.DownloadProgress
          ? (e as HttpDownloadProgressEvent).partialText ?? ''
          : (e as HttpResponse<string>).body ?? ''),
        catchError(err => of(`Error: ${err.message}`)),
      );
  }
}
