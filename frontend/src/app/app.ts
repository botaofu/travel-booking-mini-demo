import { Component } from '@angular/core';
import { FlightList } from './flight-list/flight-list';

@Component({
  selector: 'app-root',
  imports: [FlightList],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {}
