import { Component, inject, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './layout.component.html',
  styleUrl: './layout.component.css'
})
export class LayoutComponent implements OnInit, OnDestroy {
  authService = inject(AuthService);
  notificationService = inject(NotificationService);

  ngOnInit() {
    this.notificationService.getAllNotifications().subscribe();
    this.notificationService.connectWebSocket();
  }

  ngOnDestroy() {
    this.notificationService.disconnectWebSocket();
  }

  logout(event: Event) {
    event.preventDefault();
    this.authService.logout();
  }

  markNotificationsRead() {
    if (this.notificationService.unreadCount() > 0) {
      this.notificationService.markAllAsRead().subscribe();
    }
  }
}
