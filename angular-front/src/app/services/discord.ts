import { Service, inject } from '@angular/core';
import { HttpClient, HttpContext } from '@angular/common/http';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../config';
import { DiscordLinkCode, DiscordLinkStatus } from '../model/discord.model';
import { SKIP_LOADING } from '../interceptors/loading-interceptor-interceptor';

const DISCORD_URL = `${GATEWAY_URL}/CREDIT-SERVICE/discord-links/me`;

@Service()
export class DiscordService {
  private http = inject(HttpClient);

  getStatus(background = false): Observable<DiscordLinkStatus> {
    return this.http.get<DiscordLinkStatus>(DISCORD_URL, {
      context: new HttpContext().set(SKIP_LOADING, background),
    });
  }

  createCode(): Observable<DiscordLinkCode> {
    return this.http.post<DiscordLinkCode>(`${DISCORD_URL}/code`, null);
  }

  unlink(): Observable<void> {
    return this.http.delete<void>(DISCORD_URL);
  }
}
