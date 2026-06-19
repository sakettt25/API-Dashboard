import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MonitorService } from '../../core/services/monitor.service';
import { ApiResponse } from '../../core/models/api.models';
import { RouterModule } from '@angular/router';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit {
  private monitorService = inject(MonitorService);

  apis: ApiResponse[] = [];
  upCount = 0;
  downCount = 0;
  recentApis: ApiResponse[] = [];

  ngOnInit() {
    this.monitorService.getAllApis().subscribe(data => {
      this.apis = data;
      this.upCount = data.filter(a => a.currentStatus === 'UP').length;
      this.downCount = data.filter(a => a.currentStatus === 'DOWN').length;
      
      // Sort by updated descending and take top 5
      this.recentApis = [...data].sort((a, b) => new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime()).slice(0, 5);
    });
  }
}
