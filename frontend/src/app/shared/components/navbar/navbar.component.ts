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

  readonly navItems = [
    { label: 'Dashboard', path: '/dashboard' },
    { label: 'Items', path: '/items' },
    { label: 'Warehouses', path: '/warehouses' },
    { label: 'Receipts', path: '/receipts' },
    { label: 'Issues', path: '/issues' },
    { label: 'Transfers', path: '/transfers' }
  ];

  toggleMenu(): void {
    this.menuOpen = !this.menuOpen;
  }

  closeMenu(): void {
    this.menuOpen = false;
  }
}
