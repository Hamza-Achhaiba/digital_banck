import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class ReportsService {
  private base = `${environment.backendHost}/api`;
  constructor(private http: HttpClient) {}

  getRecentTransactions(size: number = 10): Observable<any[]> {
    return this.http.get<any[]>(`${this.base}/transactions/recent?size=${size}`);
  }

  getAccountDistribution(): Observable<any> {
    return this.http.get<any>(`${this.base}/accounts/distribution`);
  }

  getPendingActions(): Observable<any> {
    return this.http.get<any>(`${this.base}/pending/actions`);
  }

  exportTransactions(format: string = 'csv', size: number = 10) {
    return this.http.get(`${this.base}/export/transactions?format=${format}&size=${size}`, { responseType: 'blob' as 'json' });
  }

  exportDashboard(period: string = 'MONTH', format: string = 'csv') {
    return this.http.get(`${this.base}/export/dashboard?period=${period}&format=${format}`, { responseType: 'blob' as 'json' });
  }

  getAudit(size: number = 20) { return this.http.get<any[]>(`${this.base}/admin/audit?size=${size}`); }
}
