import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpEventType, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, TestRequest, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideMarkdown } from 'ngx-markdown';
import { AuthService } from '../auth/auth';
import { BotUi } from './bot-ui';

describe('BotUi', () => {
  let fixture: ComponentFixture<BotUi>;
  let page: HTMLElement;
  let http: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [BotUi],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideMarkdown(),
        { provide: AuthService, useValue: { hasRole: (role: string) => role === 'CLIENT' } },
      ],
    });
    fixture = TestBed.createComponent(BotUi);
    page = fixture.nativeElement;
    http = TestBed.inject(HttpTestingController);
    await fixture.whenStable();
  });

  async function ask(question: string): Promise<TestRequest> {
    const input = page.querySelector('input')!;
    input.value = question;
    input.dispatchEvent(new Event('input'));
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    return http.expectOne(r => r.url.endsWith('/EBANK-BOT/chatStream'));
  }

  const texts = (css: string) => [...page.querySelectorAll(css)].map(e => e.textContent!.trim());

  it('keeps the questions and the answers of the conversation', async () => {
    const first = await ask('Hello');
    expect(texts('.user')).toEqual(['Hello']);
    expect(texts('.bot')[0]).toContain('Thinking');

    first.event({ type: HttpEventType.DownloadProgress, loaded: 2, partialText: 'Good' } as never);
    await fixture.whenStable();
    expect(texts('.bot')).toEqual(['Good']);
    first.flush('Good morning');

    const second = await ask('My accounts?');
    second.flush('You have 5');
    await fixture.whenStable();

    expect(texts('.user')).toEqual(['Hello', 'My accounts?']);
    expect(texts('.bot')).toEqual(['Good morning', 'You have 5']);
    expect(second.request.params.get('conversationId')).toBe(first.request.params.get('conversationId'));
  });

  it('says when the assistant cannot answer', async () => {
    (await ask('Hello')).flush('', { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(texts('.bot')[0]).toContain('could not answer');
  });

  it('starts a new conversation', async () => {
    const first = await ask('Hello');
    first.flush('Hi');
    await fixture.whenStable();
    page.querySelector<HTMLButtonElement>('.page-header button')!.click();
    await fixture.whenStable();
    expect(page.querySelector('.message')).toBeNull();

    const second = await ask('Hello again');
    expect(second.request.params.get('conversationId')).not.toBe(first.request.params.get('conversationId'));
  });
});
