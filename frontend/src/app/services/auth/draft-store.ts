import { Injectable, inject } from '@angular/core';
import { SessionStore } from './session-store';

interface Draft {
  userId: string;
  value: unknown;
}

const PREFIX = 'passeport.draft.';

/** Keeps what the user is typing while the login is restarted. Forms use it through `appKeepDraft`. */
@Injectable({ providedIn: 'root' })
export class DraftStore {
  private readonly sessions = inject(SessionStore);
  private readonly sources = new Map<string, () => unknown>();

  /** Declares a form in progress. Call the returned function when the form closes. */
  register(key: string, read: () => unknown): () => void {
    this.sources.set(key, read);
    return () => {
      if (this.sources.get(key) === read) {
        this.sources.delete(key);
      }
    };
  }

  /** Called just before leaving for the login page. */
  saveAll(): void {
    const userId = this.sessions.session()?.user.id;
    if (!userId) {
      return;
    }
    for (const [key, read] of this.sources) {
      const draft: Draft = { userId, value: read() };
      sessionStorage.setItem(PREFIX + key, JSON.stringify(draft));
    }
  }

  /** Gives a draft back once, and only to the user who typed it. */
  take(key: string): unknown {
    const stored = sessionStorage.getItem(PREFIX + key);
    sessionStorage.removeItem(PREFIX + key);
    if (stored === null) {
      return undefined;
    }
    const draft = JSON.parse(stored) as Draft;
    return draft.userId === this.sessions.session()?.user.id ? draft.value : undefined;
  }
}
