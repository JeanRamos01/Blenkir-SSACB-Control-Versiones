import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class StaffApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  secretariatUsers(){return this.http.get<any[]>(`${this.base}/secretariat-users`);}
  createSecretariatUser(x:any){return this.http.post<any>(`${this.base}/secretariat-users`,x);}
  secretariatStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/secretariat-users/${id}/status`,{},{params:{active}});}
  teachers(){return this.http.get<any[]>(`${this.base}/teachers`);}
  addTeacher(x:any){return this.http.post(`${this.base}/teachers`,x);}
  updateTeacher(id:number,x:any){return this.http.put<any>(`${this.base}/teachers/${id}`,x);}
  teacherStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/teachers/${id}/status`,{}, {params:{active}});}
  staff(){return this.http.get<any[]>(`${this.base}/staff`);}
  saveStaff(x:any){return x.id?this.http.put<any>(`${this.base}/staff/${x.id}`,x):this.http.post<any>(`${this.base}/staff`,x);}
  staffStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/staff/${id}/status`,{}, {params:{active}});}
}
