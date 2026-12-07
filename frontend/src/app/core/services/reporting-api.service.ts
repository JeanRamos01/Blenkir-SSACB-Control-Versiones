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
  academicYears(){return this.http.get<any[]>(`${this.base}/calendar/years`);}
  periods(yearId:number){return this.http.get<any[]>(`${this.base}/calendar/years/${yearId}/periods`);}
  ranking(filters:any={}){let p=new HttpParams();Object.keys(filters).forEach(key=>{const value=filters[key];if(value!==null&&value!==undefined&&value!=='')p=p.set(key,value);});return this.http.get<any>(`${this.base}/reports/ranking`,{params:p});}
  consolidated(filters:any={}){let p=new HttpParams();Object.keys(filters).forEach(key=>{const value=filters[key];if(value!==null&&value!==undefined&&value!=='')p=p.set(key,value);});return this.http.get<any>(`${this.base}/reports/consolidated`,{params:p});}
  exportConsolidated(format:'csv'|'xlsx',filters:any={}){let p=new HttpParams();Object.keys(filters).forEach(key=>{const value=filters[key];if(value!==null&&value!==undefined&&value!=='')p=p.set(key,value);});return this.http.get(`${this.base}/reports/consolidated/export.${format}`,{params:p,responseType:'blob'});}
  audit(){return this.http.get<any[]>(`${this.base}/audit`);}
  pagedAudit(page=0,size=20,usuario='',entidad='',desde='',hasta=''){
    let p=new HttpParams().set('page',page).set('size',size);
    if(usuario)p=p.set('usuario',usuario);if(entidad)p=p.set('entidad',entidad);
    if(desde)p=p.set('desde',desde);if(hasta)p=p.set('hasta',hasta);
    return this.http.get<any>(`${this.base}/audit/page`,{params:p});
  }
  exportGroups(){
    return this.http.get<{grado:string;seccion:string}[]>(`${this.base}/exports/siagie/groups`);
  }
  validateExport(filters:any={}){
    let params=new HttpParams();Object.keys(filters).forEach(key=>{const value=filters[key];if(value!==null&&value!==undefined&&value!=='')params=params.set(key,value);});
    return this.http.get<any>(`${this.base}/exports/siagie/validation`,{params});
  }
  downloadExport(path:'students'|'enrollments'|'competencies',format:'csv'|'xlsx',grado:string,seccion:string,filters:any={}){
    let params=new HttpParams().set('grado',grado).set('seccion',seccion);
    Object.keys(filters).forEach(key=>{const value=filters[key];if(value!==null&&value!==undefined&&value!=='')params=params.set(key,value);});
    return this.http.get(`${this.base}/exports/siagie/${path}.${format}`,{params,responseType:'blob'});
  }
}
