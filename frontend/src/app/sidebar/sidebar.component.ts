import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './sidebar.component.html',
  styleUrls: ['./sidebar.component.css']
})
export class SidebarComponent implements OnInit {
  isAuthenticated = false;
  isAdmin = false;
  isClient = false;
  userName = '';
  clientId: number | null = null;

  constructor(public authService: AuthService, private router: Router) {}

  ngOnInit(): void {
    this.authService.currentUser$.subscribe(user => {
      this.isAuthenticated = !!user;
      this.isAdmin = this.authService.isAdmin();
      this.isClient = this.authService.isClient();
      this.userName = user?.nom || '';
      this.clientId = user?.clientId || null;
    });
  }

  logout(): void {
    this.authService.logout();
  }

  goToMyAccounts(): void {
    if (this.clientId) {
      this.router.navigate(['/client-accounts', this.clientId]);
    }
  }
}
