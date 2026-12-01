import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AcademicApiService } from '../../core/services/academic-api.service';

@Component({
  selector:'app-academic-periods',
  standalone:true,
  imports:[CommonModule,FormsModule],
  template:`
  <div class="page-head"><div><h2>Años y periodos académicos</h2><p>Configuración institucional de los cuatro periodos.</p></div></div>
  <div *ngIf="message" class="alert" [class.alert-danger]="error" [class.alert-success]="!error">{{message}}</div>
  <div class="split">
    <section class="panel"><h3>Crear año escolar</h3><div class="d-grid gap-2">
      <input class="form-control" type="number" placeholder="Año" [(ngModel)]="year.year">
      <input class="form-control" type="date" [(ngModel)]="year.startDate">
      <input class="form-control" type="date" [(ngModel)]="year.endDate">
      <button class="btn btn-primary" [disabled]="!year.year||!year.startDate||!year.endDate" (click)="createYear()">Crear y generar cuatro periodos</button>
    </div></section>
    <section class="panel"><h3>Años registrados</h3><select class="form-select" [(ngModel)]="selectedYear" (ngModelChange)="loadPeriods()"><option [ngValue]="null">Selecciona año</option><option *ngFor="let y of years" [ngValue]="y.id">{{y.year}} · {{y.status}}</option></select></section>
  </div>
  <div class="panel mt-3"><h3>Periodos</h3><div class="table-responsive"><table class="table"><thead><tr><th>Periodo</th><th>Inicio</th><th>Fin</th><th>Estado</th><th>Acciones</th></tr></thead><tbody>
    <tr *ngFor="let p of periods">
      <td>{{p.name}}</td><td><input class="form-control" type="date" [(ngModel)]="p.startDate"></td><td><input class="form-control" type="date" [(ngModel)]="p.endDate"></td><td>{{p.status}}</td>
      <td class="d-flex gap-1"><button class="btn btn-sm btn-outline-primary" [disabled]="p.status==='CLOSED'" (click)="configure(p)">Guardar</button><button class="btn btn-sm btn-outline-success" [disabled]="p.status==='CLOSED'||p.status==='OPEN'" (click)="open(p)">Abrir</button><button class="btn btn-sm btn-outline-danger" [disabled]="p.status==='CLOSED'" (click)="close(p)">Cerrar</button></td>
    </tr><tr *ngIf="!periods.length"><td colspan="5" class="text-center text-muted">Selecciona un año escolar.</td></tr>
  </tbody></table></div></div>`
})
export class AcademicPeriodsComponent implements OnInit {
  private api=inject(AcademicApiService);
  years:any[]=[]; periods:any[]=[]; selectedYear:number|null=null;
  year:any={year:new Date().getFullYear(),startDate:'',endDate:''};
  message='';error=false;

  ngOnInit(){this.loadYears();}
  loadYears(){this.api.academicYears().subscribe({next:x=>{this.years=x;if(!this.selectedYear&&x.length)this.selectedYear=x[0].id;this.loadPeriods()},error:e=>this.failure(e)});}
  loadPeriods(){if(!this.selectedYear){this.periods=[];return;}this.api.academicPeriods(this.selectedYear).subscribe({next:x=>this.periods=x,error:e=>this.failure(e)});}
  createYear(){this.api.createAcademicYear(this.year).subscribe({next:()=>{this.message='Año y periodos creados.';this.error=false;this.loadYears()},error:e=>this.failure(e)});}
  configure(p:any){this.api.configureAcademicPeriod(p.id,{startDate:p.startDate,endDate:p.endDate}).subscribe({next:()=>{this.message='Fechas actualizadas.';this.error=false},error:e=>this.failure(e)});}
  open(p:any){this.api.openAcademicPeriod(p.id).subscribe({next:()=>{this.message='Periodo abierto.';this.error=false;this.loadPeriods()},error:e=>this.failure(e)});}
  close(p:any){const reason=prompt('Justificación obligatoria para el cierre anticipado:');if(!reason?.trim())return;this.api.closeAcademicPeriod(p.id,reason.trim()).subscribe({next:()=>{this.message='Periodo cerrado.';this.error=false;this.loadPeriods()},error:e=>this.failure(e)});}
  failure(e:any){this.message=e?.error?.message||'No se pudo completar la operación.';this.error=true;}
}
