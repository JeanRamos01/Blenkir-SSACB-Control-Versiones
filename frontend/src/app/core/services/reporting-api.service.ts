import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class ReportingApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  courses(){return this.http.get<any[]>(`${this.base}/courses`);}
  grades(courseId?:number){let p=new HttpParams();if(courseId)p=p.set('courseId',courseId);return this.http.get<any[]>(`${this.base}/academic/grades`,{params:p});}
  attendance(courseId?:number){let p=new HttpParams();if(courseId)p=p.set('courseId',courseId);return this.http.get<any[]>(`${this.base}/academic/attendance`,{params:p});}
  reports(){return this.http.get<any>(`${this.base}/reports`);}
  audit(){return this.http.get<any[]>(`${this.base}/audit`);}
  pagedAudit(page=0,size=20,usuario='',entidad='',desde='',hasta=''){
    let p=new HttpParams().set('page',page).set('size',size);
    if(usuario)p=p.set('usuario',usuario);if(entidad)p=p.set('entidad',entidad);
    if(desde)p=p.set('desde',desde);if(hasta)p=p.set('hasta',hasta);
    return this.http.get<any>(`${this.base}/audit/page`,{params:p});
  }
  downloadExport(path:'students'|'enrollments'|'competencies',format:'csv'|'xlsx'='csv'){
    return this.http.get(`${this.base}/exports/siagie/${path}.${format}`,{responseType:'blob'});
  }
}
