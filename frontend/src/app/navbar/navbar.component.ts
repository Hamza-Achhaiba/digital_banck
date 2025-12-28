import { Component, OnInit, HostBinding } from '@angular/core';
import { RouterLink, Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { AuthService } from '../services/auth.service';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink, CommonModule],
  templateUrl: './navbar.component.html',
  styleUrls: ['./navbar.component.css'],
})
export class NavbarComponent implements OnInit {
  isAuthenticated = false;
  isAdmin = false;
  isClient = false;
  userName = '';
  clientId: number | null = null;
  avatarUrl = '';
  isExpanded = false;
  @HostBinding('class.expanded') get expanded() { return this.isExpanded }

  constructor(public authService: AuthService, private router: Router, private http: HttpClient) {}

  ngOnInit(): void {
    this.authService.currentUser$.subscribe(user => {
      this.isAuthenticated = !!user;
      this.isAdmin = this.authService.isAdmin();
      this.isClient = this.authService.isClient();
      this.userName = user?.nom || '';
      this.clientId = user?.clientId || null;
      // set avatar URL to the authenticated user's avatar endpoint
      this.avatarUrl = `${environment.backendHost}/api/users/me/avatar?ts=${Date.now()}`;
    });
  }

  toggleSidebar(){
    this.isExpanded = !this.isExpanded;
  }

  logout(): void {
    this.authService.logout();
  }

  goToMyAccounts(): void {
    if (this.clientId) {
      this.router.navigate(['/client-accounts', this.clientId]);
    }
  }

  uploadMyAvatar(event: any) {
    const file: File = event.target.files && event.target.files[0];
    if (!file) return;
    const fd = new FormData();
    fd.append('file', file);
    this.http.post(`${environment.backendHost}/api/users/me/avatar`, fd).subscribe(() => {
      // force reload of avatar (cache bust)
      this.avatarUrl = `${environment.backendHost}/api/users/me/avatar?ts=${Date.now()}`;
    }, err => {
      console.error('Upload failed', err);
      alert('Erreur lors de l\'upload de la photo');
    });
  }

  performSearch(q: string): void {
    if (!q || q.trim().length === 0) return;
    // navigate to clients and pass query as hash param
    this.router.navigate(['/clients'], { queryParams: { q: q } });
  }
}
