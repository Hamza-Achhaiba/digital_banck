import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ClientService } from '../services/client.service';
import { AccountsService } from '../services/accounts.service';
import { Client } from '../model/client.model';
import { Compte } from '../model/account.model';
import { CommonModule } from '@angular/common';
import { forkJoin } from 'rxjs';
import { RouterLink } from '@angular/router';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-client-accounts',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './client-accounts.component.html',
})
export class ClientAccountsComponent implements OnInit {
  clientId!: number;
  client: Client | null = null;
  comptes: Compte[] = [];
  errorMessage: string = '';
  loading: boolean = true;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private clientService: ClientService,
    private accountsService: AccountsService,
    private cdr: ChangeDetectorRef,
    public auth: AuthService
  ) {}

  ngOnInit(): void {
    this.clientId = +this.route.snapshot.params['id'];
    console.log('🔍 Client ID:', this.clientId);

    forkJoin({
      client: this.clientService.getClientById(this.clientId),
      comptes: this.accountsService.getAccountsByClient(this.clientId)
    }).subscribe({
      next: (result) => {
        console.log('✅ Données reçues:', result);
        this.client = result.client;
        this.comptes = result.comptes;
        this.loading = false;
        this.cdr.detectChanges();
        console.log('🏁 Loading set to false');
      },
      error: (err) => {
        console.error('❌ Erreur:', err);
        this.errorMessage = 'Erreur lors du chargement des données';
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }

  viewDetails(compte: Compte): void {
    console.log('👉 Navigation vers:', compte.id);
    this.router.navigate(['/accounts', compte.id]);
  }

  // Client avatars removed from UI: upload/display functionality disabled
}
