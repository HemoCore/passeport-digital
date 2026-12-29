import { NgTemplateOutlet } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { Space } from '../../models/auth';
import { Auth } from '../../services/auth/auth';
import { CurrentUser, NAVIGATION } from '../navigation';

@Component({
  selector: 'app-sidebar',
  imports: [NgTemplateOutlet, RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.scss',
})
export class Sidebar {
  readonly space = input.required<Space>();
  readonly user = input.required<CurrentUser>();

  protected readonly auth = inject(Auth);
  protected readonly menu = computed(() => NAVIGATION[this.space()]);
}