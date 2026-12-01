import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AcademicApiService } from '../../core/services/academic-api.service';
import { AuthService } from '../../core/auth.service';

@Component({
  selector:'app-academic-corrections',
  standalone:true,
  imports:[CommonModule,FormsModule],
  template:`
  <div class="page-head"><div><h2>Solicitudes de corrección</h2><p>Control administrativo de modificaciones en periodos cerrados.</p></div></div>
  <div *ngIf="message" class="alert" [class.alert-danger]="error" [class.alert-success]="!error">{{message}}</div>
  <div class="panel"><div class="table-responsive"><table class="table"><thead><tr><th>Solicitud</th><th>Tipo</th><th>Valor actual</th><th>Valor propuesto</th><th>Motivo</th><th>Estado</th><th *ngIf="admin">Acciones</th></tr></thead><tbody>
    <tr *ngFor="let r of items"><td>#{{r.id}}</td><td>{{r.recordType}}</td><td>{{r.previousValue||'—'}}</td><td>{{r.proposedValue}}</td><td>{{r.reason}}</td><td>{{r.status}}</td><td *ngIf="admin" class="d-flex gap-1"><button class="btn btn-sm btn-success" [disabled]="r.status!=='PENDING'" (click)="approve(r)">Aprobar</button><button class="btn btn-sm btn-danger" [disabled]="r.status!=='PENDING'" (click)="reject(r)">Rechazar</button></td></tr>
    <tr *ngIf="!items.length"><td [attr.colspan]="admin?7:6" class="text-center text-muted">No hay solicitudes.</td></tr>
  </tbody></table></div></div>`
})
export class AcademicCorrectionsComponent implements OnInit {
  private api=inject(AcademicApiService); auth=inject(AuthService);
  items:any[]=[];message='';error=false;
  get admin(){return this.auth.role==='ADMINISTRADOR';}
  ngOnInit(){this.load();}
  load(){const call=this.admin?this.api.pendingCorrections():this.api.myCorrections();call.subscribe({next:(x:any)=>this.items=x.content||x,error:e=>this.failure(e)});}
  approve(r:any){const response=prompt('Respuesta administrativa (opcional):')||'';this.api.approveCorrection(r.id,response).subscribe({next:()=>{this.message='Corrección aprobada y aplicada.';this.error=false;this.load()},error:e=>this.failure(e)});}
  reject(r:any){const response=prompt('Motivo del rechazo (opcional):')||'';this.api.rejectCorrection(r.id,response).subscribe({next:()=>{this.message='Solicitud rechazada.';this.error=false;this.load()},error:e=>this.failure(e)});}
  failure(e:any){this.message=e?.error?.message||'No se pudo procesar la solicitud.';this.error=true;}
}
