import { Component, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { AsyncPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, Observable, of } from 'rxjs';
import { LoadingService } from '../services/loading';
import { MarkdownComponent } from 'ngx-markdown';

@Component({
  imports: [FormsModule, AsyncPipe, MarkdownComponent],
  selector: 'app-bot-ui',
  styleUrl: './bot-ui.css',
  templateUrl: './bot-ui.html',
})
export class BotUi {
  private http = inject(HttpClient);
  public loadService = inject(LoadingService);

  query = '';
  response$?: Observable<string>;
  // one id per page visit so the bot remembers the conversation
  private conversationId = crypto.randomUUID();

  askAgent() {
    const query = this.query.trim();
    if (!query) return;
    const params = new HttpParams().set('query', query).set('conversationId', this.conversationId);
    this.response$ = this.http
      .get('http://localhost:9999/EBANK-BOT/chat', { params, responseType: 'text' })
      .pipe(catchError(err => of(`Error: ${err.message}`)));
  }
}
