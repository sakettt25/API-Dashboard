import { Routes } from '@angular/router';
import { LoginComponent } from './features/auth/login/login.component';
import { RegisterComponent } from './features/auth/register/register.component';
import { LayoutComponent } from './features/layout/layout.component';
import { DashboardComponent } from './features/dashboard/dashboard.component';
import { ApiListComponent } from './features/apis/api-list/api-list.component';
import { ApiFormComponent } from './features/apis/api-form/api-form.component';
import { ApiDetailComponent } from './features/apis/api-detail/api-detail.component';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  {
    path: '',
    component: LayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: DashboardComponent },
      { path: 'apis', component: ApiListComponent },
      { path: 'apis/new', component: ApiFormComponent },
      { path: 'apis/:id/edit', component: ApiFormComponent },
      { path: 'apis/:id', component: ApiDetailComponent }
    ]
  },
  { path: '**', redirectTo: 'login' }
];
