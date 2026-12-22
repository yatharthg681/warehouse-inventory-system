import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './navbar.component.html',
  styleUrl: './navbar.component.css'
})
export class NavbarComponent {
  menuOpen = false;
  readonly groups = [
    { label: 'Overview', items: [{ label: 'Dashboard', path: '/dashboard', icon: '▦' }] },
    { label: 'Inventory', items: [
      { label: 'Items', path: '/items', icon: '□' },
      { label: 'Warehouses', path: '/warehouses', icon: '▤' }
    ] },
    { label: 'Stock movements', items: [
      { label: 'Receipts', path: '/receipts', icon: '↓' },
      { label: 'Issues', path: '/issues', icon: '↑' },
      { label: 'Transfers', path: '/transfers', icon: '⇄' }
    ] }
  ];
  toggleMenu(): void { this.menuOpen = !this.menuOpen; }
  closeMenu(): void { this.menuOpen = false; }
}
