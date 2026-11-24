import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';

import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-home',
  standalone: true,
  template: `
    <main>
      <h1 id="space-title">{{ title }}</h1>

      @if (auth.user(); as user) {
        <p>Bienvenue {{ user.firstName }} {{ user.lastName }}.</p>
        <p>Vous êtes connecté avec le rôle {{ user.role }}.</p>
      }
    </main>
  `,
  styles: [`
    main {
      max-width: 1000px;
      margin: 32px auto;
      padding: 24px;
      background: white;
      border-radius: 12px;
    }
  `]
})
export class Home {
  readonly auth = inject(AuthService);

  private readonly route = inject(ActivatedRoute);

  readonly title = this.route.snapshot.data['title'] as string;
}