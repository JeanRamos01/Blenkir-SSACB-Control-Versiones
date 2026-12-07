import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ReportingApiService } from '../../core/services/reporting-api.service';

@Component({selector:'app-audit',standalone:true,imports:[CommonModule,FormsModule],template:`
<div class="page-head"><div><h2>Bitácora de auditoría</h2><p>Auditoría paginada y filtrable de operaciones administrativas.</p></div><button class="btn btn-outline-secondary" (click)="load()"><i class="bi bi-arrow-clockwise"></i> Actualizar</button></div>
<div class="panel"><div class="form-grid mb-3"><input class="form-control search-input" [(ngModel)]="usuario" placeholder="Usuario"><input class="form-control" [(ngModel)]="entidad" placeholder="Entidad"><input class="form-control" type="date" [(ngModel)]="desde"><input class="form-control" type="date" [(ngModel)]="hasta"><button class="btn btn-primary" (click)="load()">Buscar</button></div><div class="table-responsive"><table class="table table-hover"><thead><tr><th>Fecha</th><th>Usuario</th><th>Acción</th><th>Entidad</th><th>Referencia</th><th>Motivo</th></tr></thead><tbody><tr *ngFor="let x of items"><td>{{x.fecha|date:'short'}}</td><td>{{x.usuario}}</td><td>{{x.accion}}</td><td>{{x.entidad}}</td><td>{{x.referencia}}</td><td>{{x.motivo||'—'}}</td></tr><tr *ngIf="!items.length"><td colspan="6" class="text-muted text-center">No hay movimientos en el filtro.</td></tr></tbody></table></div><div class="d-flex justify-content-end gap-2 mt-2"><button class="btn btn-outline-secondary" [disabled]="page===0" (click)="previous()">Anterior</button><button class="btn btn-outline-secondary" [disabled]="last" (click)="next()">Siguiente</button></div></div>`})
export class AuditComponent implements OnInit {
  private api=inject(ReportingApiService);items:any[]=[];usuario='';entidad='';desde='';hasta='';page=0;last=true;ngOnInit(){this.load();}
  load(){this.api.pagedAudit(this.page,20,this.usuario,this.entidad,this.desde,this.hasta).subscribe((x:any)=>{this.items=x.content||[];this.last=x.last===true});}
  previous(){if(this.page>0){this.page--;this.load();}}
  next(){if(!this.last){this.page++;this.load();}}
}
