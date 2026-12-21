import { Component, input } from '@angular/core';

@Component({
  selector: 'app-header',
  templateUrl: './header.html',
  styleUrl: './header.scss',
})
export class Header {
  readonly title = input.required<string>();
  /** Shown as a badge next to the title (validator space only). */
  readonly roleBadge = input<string | null>(null);

  /** The academic year starts in September: "2026 — 2027". */
  protected readonly academicYear = Header.academicYear(new Date());

  private static academicYear(today: Date): string {
    const start = today.getMonth() >= 8 ? today.getFullYear() : today.getFullYear() - 1;
    return `${start} — ${start + 1}`;
  }
}