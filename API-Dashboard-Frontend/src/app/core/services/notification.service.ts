import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { NotificationResponse } from '../models/api.models';
import { webSocket, WebSocketSubject } from 'rxjs/webSocket';
import { AuthService } from './auth.service';

@Injectable({
  providedIn: 'root'
})
export class NotificationService {
  private readonly API_URL = '/api/notifications';
  private wsSubject: WebSocketSubject<NotificationResponse> | null = null;
  
  public notifications = signal<NotificationResponse[]>([]);
  public unreadCount = signal<number>(0);

  constructor(private http: HttpClient, private authService: AuthService) {}

  // REST endpoints
  getAllNotifications(): Observable<NotificationResponse[]> {
    return this.http.get<NotificationResponse[]>(this.API_URL).pipe(
      tap(notifs => {
        this.notifications.set(notifs);
        this.updateUnreadCount(notifs);
      })
    );
  }

  getUnreadNotifications(): Observable<NotificationResponse[]> {
    return this.http.get<NotificationResponse[]>(`${this.API_URL}/unread`);
  }

  markAsRead(id: number): Observable<NotificationResponse> {
    return this.http.patch<NotificationResponse>(`${this.API_URL}/${id}/read`, {}).pipe(
      tap(() => this.getAllNotifications().subscribe()) // Refresh list
    );
  }

  markAllAsRead(): Observable<{updatedCount: number}> {
    return this.http.patch<{updatedCount: number}>(`${this.API_URL}/read-all`, {}).pipe(
      tap(() => this.getAllNotifications().subscribe()) // Refresh list
    );
  }

  // WebSocket
  connectWebSocket(): void {
    const token = this.authService.getToken();
    if (!token) return;

    if (!this.wsSubject || this.wsSubject.closed) {
      // Pass token in URL or protocols if needed, but backend expects JWT in header which WS doesn't support easily.
      // Assuming backend uses standard WS or token as query param, or we might need a workaround.
      // Let's just use standard WS connection. If it fails, backend needs token as query param.
      // Usually, Spring Security can read token from query param `?token=` if configured, or from the first message.
      // For now, we'll append token to URL just in case, or connect directly.
      const wsUrl = `ws://${window.location.host}/ws/notifications?token=${token}`;
      this.wsSubject = webSocket(wsUrl);

      this.wsSubject.subscribe({
        next: (msg: NotificationResponse) => {
          this.notifications.update(current => [msg, ...current]);
          this.unreadCount.update(c => c + 1);
        },
        error: err => console.error('WebSocket Error:', err),
        complete: () => console.log('WebSocket connection closed')
      });
    }
  }

  disconnectWebSocket(): void {
    if (this.wsSubject) {
      this.wsSubject.complete();
      this.wsSubject = null;
    }
  }

  private updateUnreadCount(notifs: NotificationResponse[]) {
    this.unreadCount.set(notifs.filter(n => !n.read).length);
  }
}
