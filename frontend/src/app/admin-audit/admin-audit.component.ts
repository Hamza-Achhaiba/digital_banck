import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReportsService } from '../services/reports.service';

@Component({
  selector: 'app-admin-audit',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './admin-audit.component.html'
})
export class AdminAuditComponent implements OnInit {
  audits: any[] = [];
  loading = true;
  error = '';
  constructor(private reports: ReportsService) {}

  ngOnInit(): void {
    this.reports.getAudit(50).subscribe(a => { this.audits = a; this.loading = false; }, err => { this.error = 'Erreur chargement audit'; this.loading = false; });
  }
}
