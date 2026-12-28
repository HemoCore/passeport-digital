import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';
import { Space } from '../../models/auth';
import { Auth } from '../../services/auth/auth';
import { Header } from '../header/header';
import { toCurrentUser } from '../navigation';
import { Sidebar } from '../sidebar/sidebar';

/** Data merged from the active route and its parents (see app.routes.ts). */
interface LayoutRouteData {
  space?: Space;
  title?: string;
}

/**
 * Common layout: sidebar on the left, header and page content on the right.
 * It reads the active route's data to choose the menu and the page title.
 */
@Component({
  selector: 'app-shell',
  imports: [Header, RouterOutlet, Sidebar],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {
  private readonly router = inject(Router);
  private readonly auth = inject(Auth);

  private readonly routeData = toSignal(
    this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      map(() => this.readRouteData()),
    ),
    { initialValue: this.readRouteData() },
  );

  protected readonly space = computed<Space>(() => this.routeData().space ?? 'APPRENTICE');
  /** Never null here: the guards only open the layout to a signed-in user. */
  protected readonly user = computed(() => toCurrentUser(this.auth.user()!));

  /** Dashboards have no title in the routes: they greet the user instead. */
  protected readonly title = computed(
    () => this.routeData().title ?? `Bonjour ${this.user().firstName},`,
  );

  protected readonly roleBadge = computed(() =>
    this.space() === 'VALIDATOR' ? this.user().role : null,
  );

  private readRouteData(): LayoutRouteData {
    let route = this.router.routerState.snapshot.root;
    let data: LayoutRouteData = { ...route.data };
    while (route.firstChild) {
      route = route.firstChild;
      data = { ...data, ...route.data };
    }
    return data;
  }
}