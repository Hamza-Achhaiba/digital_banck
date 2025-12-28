import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, FormControl, ReactiveFormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { Router, ActivatedRoute } from '@angular/router';
import { ClientService } from '../services/client.service';
import { Client } from '../model/client.model';
import { Observable } from 'rxjs';
import { AccountsService } from '../services/accounts.service';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-clients',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './clients.component.html',
})
export class ClientsComponent implements OnInit {
  clients!: Observable<Client[]>;
  searchformGroup!: FormGroup;
  editingClientId: number | null = null;
  editForm!: FormGroup;

  expandedClientId: number | null = null;
  accountsByClient: { [key: number]: any[] } = {};
  loadingAccountsFor: number | null = null;

  constructor(private clientService: ClientService, private fb: FormBuilder, private router: Router, private accountsService: AccountsService, private route: ActivatedRoute, public authService: AuthService) {}

  // Avatar display removed: client avatars are not shown in the UI anymore

  ngOnInit(): void {
    this.searchformGroup = this.fb.group({ keyword: [''] });
    this.editForm = this.fb.group({ nom: [''], email: [''] });

    // if query param q is present, perform a search
    const q = this.route.snapshot.queryParamMap.get('q');
    if (q) {
      this.searchformGroup.patchValue({ keyword: q });
      this.handleSearchClients();
    } else {
      this.loadClients();
    }

    // ensure auth state tracked for role-based UI
    this.authService.currentUser$.subscribe(() => {
      // no-op; template reads authService.isAdmin()
    });
  }

  loadClients() {
    this.clients = this.clientService.getClients();
  }

  handleSearchClients() {
    const keyword = this.searchformGroup.value.keyword;
    this.clients = this.clientService.searchClients(keyword);
  }

  toggleAccounts(client: Client) {
    if (this.expandedClientId === client.id) {
      this.expandedClientId = null;
      return;
    }
    this.expandedClientId = client.id;
    if (!this.accountsByClient[client.id]) {
      this.loadingAccountsFor = client.id;
      this.accountsService.getAccountsByClient(client.id).subscribe(
        accounts => {
          this.accountsByClient[client.id] = accounts;
          this.loadingAccountsFor = null;
        }, err => { this.loadingAccountsFor = null; console.warn('Erreur comptes', err); }
      );
    }
  }

  handleDeleteClient(client: Client) {
    if (confirm("Voulez-vous vraiment supprimer ce client ?")) {
      this.clientService.deleteClient(client.id).subscribe(() => this.loadClients());
    }
  }

  handleClientAccounts(client: Client) {
    this.router.navigate(['/client-accounts', client.id]);
  }

  trackByClientId(index: number, client: Client): number {
    return client.id;
  }

  startEdit(client: Client) {
    this.editingClientId = client.id;
    this.editForm.patchValue({ nom: client.nom, email: client.email });
  }

  saveEdit(client: Client) {
    const updatedClient: Client = this.editForm.value;
    this.clientService.updateClient(client.id, updatedClient).subscribe(() => {
      this.editingClientId = null;
      this.loadClients();
    });
  }

  activateClient(client: Client) {
    if (!confirm('Voulez-vous vraiment activer ce client ?')) return;
    this.clientService.activateClient(client.id).subscribe(() => {
      alert('Client activé');
      this.loadClients();
    }, err => {
      console.error('Activation error', err);
      alert('Erreur lors de l\'activation');
    });
  }

  suspendClient(client: Client) {
    const message = 'Tous les comptes du client seront automatiquement suspendus. Voulez-vous continuer ?';
    if (!confirm(message)) return;
    this.clientService.suspendClient(client.id).subscribe(() => {
      // Refresh client list
      this.loadClients();
      // If accounts view is open for this client, refresh accounts to show suspended statuses
      if (this.expandedClientId === client.id) {
        this.loadingAccountsFor = client.id;
        this.accountsService.getAccountsByClient(client.id).subscribe(accounts => {
          this.accountsByClient[client.id] = accounts;
          this.loadingAccountsFor = null;
        }, err => { this.loadingAccountsFor = null; console.error('Erreur reload comptes', err); });
      }
    }, err => {
      console.error('Suspension error', err);
      alert(err.error?.message || 'Erreur lors de la suspension');
    });
  }
  cancelEdit() {
    this.editingClientId = null;
  }

  getNomControl(): FormControl {
    return this.editForm.get('nom') as FormControl;
  }

  getEmailControl(): FormControl {
    return this.editForm.get('email') as FormControl;
  }
}
