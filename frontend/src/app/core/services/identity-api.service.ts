import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class IdentityApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  secretariatUsers(){return this.http.get<any[]>(`${this.base}/secretariat-users`);}
  createSecretariatUser(x:any){return this.http.post<any>(`${this.base}/secretariat-users`,x);}
  secretariatStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/secretariat-users/${id}/status`,{},{params:{active}});}
  adminUsers(q=''){let p=new HttpParams();if(q.trim())p=p.set('q',q.trim());return this.http.get<any[]>(`${this.base}/admin/users`,{params:p});}
  resetUserPassword(id:number,password:string){return this.http.patch<any>(`${this.base}/admin/users/${id}/password`,{password});}
}
