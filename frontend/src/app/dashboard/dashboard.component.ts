import { Component, OnInit, ViewChild, ViewChildren, QueryList, ElementRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { BaseChartDirective } from 'ng2-charts';
import { Chart, registerables } from 'chart.js';
import { environment } from '../../environments/environment';
import { ReportsService } from '../services/reports.service';


Chart.register(...registerables);

// Custom simple plugin to draw center text for doughnut/radial charts
const CenterTextPlugin = {
  id: 'centerText',
  afterDraw(chart: any) {
    if (chart.config.options && chart.config.options.plugins && chart.config.options.plugins.centerText) {
      const ctx = chart.ctx;
      const centerConfig = chart.config.options.plugins.centerText;
      const txt = centerConfig.text || '';
      const fontSize = centerConfig.fontSize || 20;
      ctx.save();
      ctx.font = `${fontSize}px Inter, sans-serif`;
      ctx.fillStyle = centerConfig.color || '#1F2937';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      const x = (chart.chartArea.left + chart.chartArea.right) / 2;
      const y = (chart.chartArea.top + chart.chartArea.bottom) / 2;
      ctx.fillText(txt, x, y);
      ctx.restore();
    }
  }
};

Chart.register(CenterTextPlugin);

interface DashboardStats {
  totalClients: number;
  totalComptes: number;
  comptesEpargne: number;
  comptesCourant: number;
  soldeTotal: number;
  soldeParClient: { [key: string]: number };
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, BaseChartDirective],
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.css']
})
export class DashboardComponent implements OnInit {

  stats: DashboardStats | null = null;
  loading = true;
  errorMessage = '';
  public Math = Math;
  activeFilter: 'today'|'week'|'month'|'year' = 'month';

  public pieChartData: any = {
    labels: ['Comptes Courants', 'Comptes Épargne'],
    datasets: [{ data: [0,0], backgroundColor: ['#ff9f1c','#ffbf69'], borderWidth: 2, borderColor: '#ffffff' }]
  };
  public pieChartType: any = 'doughnut';
  public pieChartOptions: any = {
    responsive: true,
    maintainAspectRatio: false,
    cutout: '60%',
    plugins: {
      legend: { position: 'bottom' }
    },
    animation: { duration: 800, easing: 'easeOutCubic' }
  };

  public barChartData: any = {
    labels: [],
    datasets: [{
      label: 'Solde (MAD)',
      data: [],
      backgroundColor: '#ff9f1c',
      borderColor: '#ff9f1c',
      borderWidth: 1,
      borderRadius: 12,
      borderSkipped: false
    }]
  };
  public barChartType: any = 'bar';
  public barChartOptions: any = {
    responsive: true,
    maintainAspectRatio: false,
    scales: {
      x: {
        grid: { display: false }
      },
      y: {
        beginAtZero: true,
        grid: {
          color: '#cbf3f0',
          drawBorder: false
        },
        ticks: {
          callback: function(value: number) {
            return value.toLocaleString() + ' MAD';
          }
        }
      }
    },
    plugins: {
      legend: { display: false },
      tooltip: {
        enabled: true,
        backgroundColor: '#ffffff',
        titleColor: '#1F2937',
        bodyColor: '#1F2937',
        boxPadding: 6,
        padding: 10,
        callbacks: {
          label: function(context: any) {
            const value = context.parsed.y ?? context.parsed;
            const formatted = value && typeof value === 'number' ? value.toLocaleString() + ' MAD' : value;
            // trend indicator
            const before = context.dataset.data[context.dataIndex - 1];
            let trend = '';
            if (typeof before === 'number' && typeof value === 'number') {
              trend = value > before ? ' ↑' : (value < before ? ' ↓' : '');
            }
            return `${context.dataset.label || ''}: ${formatted}${trend}`;
          }
        }
      }
    }
  };

  // Area chart (smoothed) derived from bar data for trend
  public areaChartData: any = {
    labels: [],
    datasets: [
      {
        label: 'Trend',
        data: [],
        fill: true,
        backgroundColor: (ctx: any) => {
          // gradient fill using CSS vars - guard for chart readiness
          const chart = ctx && ctx.chart;
          if (!chart || !chart.ctx || !chart.chartArea) {
            return 'rgba(46,196,182,0.12)';
          }
          const style = getComputedStyle(document.documentElement);
          const seagreen = (style.getPropertyValue('--chart-seagreen') || '#2ec4b6').trim();
          const frozen = (style.getPropertyValue('--chart-frozen') || '#cbf3f0').trim();
          const gradient = chart.ctx.createLinearGradient(0, 0, 0, chart.chartArea.bottom);
          gradient.addColorStop(0, hexToRgba(seagreen, 0.28));
          gradient.addColorStop(1, hexToRgba(frozen, 0.06));
          return gradient;
        },
        borderColor: '#2ec4b6',
        tension: 0.4,
        pointRadius: 0
      }
    ]
  };

  public areaChartOptions: any = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { display: false },
      tooltip: {
        backgroundColor: '#ffffff',
        titleColor: '#1F2937',
        bodyColor: '#1F2937'
      }
    },
    scales: {
      x: { grid: { display: false } },
      y: { grid: { color: '#cbf3f0' }, ticks: { callback: (v: any) => formatCompactNumber(v) } }
    },
    animation: { duration: 900, easing: 'easeOutCubic' }
  };

  // Radial progress (doughnut used as gauge)
  public radialChartData: any = {
    labels: ['Progress'],
    datasets: [{ data: [0, 100], backgroundColor: ['#2ec4b6', '#e9eef2'], hoverOffset: 6 }]
  };
  public radialChartOptions: any = {
    responsive: true,
    maintainAspectRatio: false,
    cutout: '75%',
    rotation: -90,
    circumference: 180,
    plugins: {
      legend: { display: false },
      centerText: { text: '', fontSize: 18, color: '#1F2937' }
    }
  };

  @ViewChild(BaseChartDirective) chart?: BaseChartDirective;
  @ViewChildren(BaseChartDirective) charts!: QueryList<BaseChartDirective>;

  updating = false;

  recentTransactions: any[] = [];
  recentLoading = false;
  pending: any = null;

  constructor(private http: HttpClient, private reports: ReportsService) {}

  ngOnInit(): void {
    this.applyThemeToCharts();
    this.loadDashboardStats();
    this.loadDistribution();
    this.loadPending();
    this.loadRecentTransactions();
  }

  animateStats(): void {
    this.updating = true;
    setTimeout(() => { this.updating = false; }, 700);
  }

  loadDistribution(): void {
    this.reports.getAccountDistribution().subscribe(d => {
      const labels = Object.keys(d);
      const values = Object.values(d) as number[];
      this.pieChartData.labels = labels;
      this.pieChartData.datasets[0].data = values;
      // force chart update
      setTimeout(()=> this.chart?.update(), 60);
    }, err => console.warn('Erreur distribution', err));
  }

  refreshDistribution() {
    this.loadDistribution();
  }

  loadPending() {
    this.reports.getPendingActions().subscribe(p => this.pending = p, err => console.warn(err));
  }

  loadRecentTransactions(size: number = 10) {
    this.recentLoading = true;
    this.reports.getRecentTransactions(size).subscribe(r => {
      this.recentTransactions = r;
      this.recentLoading = false;
    }, err => { this.recentLoading = false; console.warn('Erreur recent', err); });
  }

  exportTransactions(format: string) {
    this.reports.exportTransactions(format, 20).subscribe((blob: any) => {
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `transactions_recentes.${format}`;
      a.click();
      window.URL.revokeObjectURL(url);
    });
  }

  exportDashboard(format: string) {
    this.reports.exportDashboard(this.activeFilter.toUpperCase(), format).subscribe((blob: any) => {
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `dashboard_stats_${this.activeFilter}.${format}`;
      a.click();
      window.URL.revokeObjectURL(url);
    });
  }

  private getCssVar(name: string): string {
    if (typeof document === 'undefined') { return ''; }
    return getComputedStyle(document.documentElement).getPropertyValue(name).trim();
  }

  private applyThemeToCharts(): void {
    const amber = this.getCssVar('--chart-amber') || '#ff9f1c';
    const bronze = this.getCssVar('--chart-bronze') || '#ffbf69';
    const white = this.getCssVar('--chart-white') || '#ffffff';
    const frozen = this.getCssVar('--chart-frozen') || '#cbf3f0';

    if (this.pieChartData && this.pieChartData.datasets && this.pieChartData.datasets[0]) {
      this.pieChartData.datasets[0].backgroundColor = [amber, bronze];
      this.pieChartData.datasets[0].borderColor = white;
    }

    if (this.barChartData && this.barChartData.datasets && this.barChartData.datasets[0]) {
      this.barChartData.datasets[0].backgroundColor = amber;
      this.barChartData.datasets[0].borderColor = amber;
    }

    // radial/gauge colors
    if (this.radialChartData && this.radialChartData.datasets && this.radialChartData.datasets[0]) {
      this.radialChartData.datasets[0].backgroundColor = [this.getCssVar('--chart-seagreen') || '#2ec4b6', frozen];
    }

    // tune center text colors
    if (this.pieChartOptions && this.pieChartOptions.plugins && this.pieChartOptions.plugins.centerText) {
      this.pieChartOptions.plugins.centerText.color = this.getCssVar('--text-primary') || '#1F2937';
    }
    if (this.radialChartOptions && this.radialChartOptions.plugins && this.radialChartOptions.plugins.centerText) {
      this.radialChartOptions.plugins.centerText.color = this.getCssVar('--text-primary') || '#1F2937';
    }

    if (this.barChartOptions && this.barChartOptions.scales && this.barChartOptions.scales.y && this.barChartOptions.scales.y.grid) {
      this.barChartOptions.scales.y.grid.color = frozen;
    }
  }

  loadDashboardStats(period?: 'today'|'week'|'month'|'year'): void {
    console.log('📊 Loading dashboard stats...', period ? `period=${period}` : 'default');

    // add small visual update flag
    this.loading = true;
    this.errorMessage = '';

    const p = period ? period.toUpperCase() : this.activeFilter.toUpperCase();

    this.http.get<DashboardStats>(`${environment.backendHost}/api/dashboard/stats?period=${p}`)
      .subscribe({
        next: (data) => {
          console.log('✅ Dashboard data received:', data);

          // trigger UI animation
          this.animateStats();

          // update data and charts
          this.stats = data;
          this.updateCharts(data);

          // slight delay to keep spinner minimal
          setTimeout(() => {
            this.loading = false;
          }, 200);
        },
        error: (err) => {
          console.error('❌ Erreur chargement dashboard:', err);
          this.errorMessage = 'Erreur lors du chargement des statistiques';
          this.loading = false;
        }
      });
  }

  updateCharts(data: DashboardStats): void {
    console.log('📈 Updating charts with data:', data);


    this.pieChartData.datasets[0].data = [
      data.comptesCourant,
      data.comptesEpargne
    ];
    // set doughnut center percentage
    const total = (data.comptesCourant || 0) + (data.comptesEpargne || 0);
    const pct = total ? Math.round((data.comptesCourant / total) * 100) : 0;
    if (!this.pieChartOptions.plugins) { this.pieChartOptions.plugins = {}; }
    this.pieChartOptions.plugins.centerText = { text: pct + '%', fontSize: 18, color: this.getCssVar('--text-primary') || '#1F2937' };


    if (data.soldeParClient) {
      this.barChartData.labels = Object.keys(data.soldeParClient);
      const values = Object.values(data.soldeParClient) as number[];
      this.barChartData.datasets[0].data = values;

      // area chart mirrors bar data for smooth trend
      this.areaChartData.labels = Object.keys(data.soldeParClient);
      this.areaChartData.datasets[0].data = values;

      // grouped comparison dataset (average) for grouped bar look
      const avg = values.reduce((s,n)=>s+n,0)/Math.max(values.length,1);
      // if second dataset not present, add it
      const bronze = this.getCssVar('--chart-bronze') || '#ffbf69';
      if (!this.barChartData.datasets[1]) {
        this.barChartData.datasets.push({ label: 'Average', data: values.map(()=>avg), backgroundColor: bronze, borderRadius: 12 });
      } else {
        this.barChartData.datasets[1].data = values.map(()=>avg);
        this.barChartData.datasets[1].backgroundColor = bronze;
      }

      // radial progress compute a KPI percent (e.g., ratio of comptes to clients)
      const kpiPct = data.totalClients && data.totalComptes ? Math.min(100, Math.round((data.totalComptes / (data.totalClients || 1)) * 100)) : 0;
      this.radialChartData.datasets[0].data = [kpiPct, 100 - kpiPct];
      this.radialChartOptions.plugins.centerText.text = kpiPct + '%';
    }

    // Debug: log chart state and trigger chart update to ensure rendering
    console.log('DEBUG pieChartData:', this.pieChartData);
    console.log('DEBUG barChartData:', this.barChartData);
    console.log('DEBUG areaChartData:', this.areaChartData);
    // small delay to let Angular render canvases, then update chart(s)
    setTimeout(() => {
      try {
        // update all BaseChartDirective instances (covers doughnut, bar, area, radial)
        if (this.charts && this.charts.length) {
          this.charts.forEach(c => { try { c.chart?.update(); } catch(e){ /* ignore per-chart errors */ } });
        } else {
          this.chart?.update();
        }
      } catch (err) {
        console.warn('Chart update warning:', err);
        // try updating global Chart instances as a fallback
        try {
          const charts = (window as any).Chart?.instances || [];
          charts.forEach((c: any) => c.update && c.update());
        } catch (e) {
          console.warn('Fallback chart update failed', e);
        }
      }
    }, 60);
  }

  // time filter handler (best-effort; will apply if labels look like dates)
  applyTimeFilter(filter: 'today'|'week'|'month'|'year'){
    if (this.activeFilter === filter) return; // no-op if already active
    this.activeFilter = filter;
    // fetch stats for selected period
    this.loadDashboardStats(filter);
  }
}


function formatCompactNumber(value: any) {
  if (value === null || value === undefined) { return '' }
  const num = Number(value);
  if (Math.abs(num) >= 1_000_000) return (num/1_000_000).toFixed(1) + 'M';
  if (Math.abs(num) >= 1_000) return (num/1_000).toFixed(1) + 'K';
  return num.toString();
}

function hexToRgba(hex: string, alpha: number) {
  if (!hex) return `rgba(0,0,0,${alpha})`;
  const h = hex.replace('#','').trim();
  const bigint = parseInt(h, 16);
  const r = (bigint >> 16) & 255;
  const g = (bigint >> 8) & 255;
  const b = bigint & 255;
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}
