import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class GuardianApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  students(){return this.http.get<any[]>(`${this.base}/students`);}
  guardians(){return this.http.get<any[]>(`${this.base}/guardians`);}
  addGuardian(x:any){return this.http.post(`${this.base}/guardians`,x);}
  updateGuardian(id:number,x:any){return this.http.put<any>(`${this.base}/guardians/${id}`,x);}
  guardianStatus(id:number,active:boolean){return this.http.patch<any>(`${this.base}/guardians/${id}/status`,{}, {params:{active}});}
  linkGuardian(guardianId:number,studentId:number,parentesco:string){return this.http.post(`${this.base}/guardians/${guardianId}/link/${studentId}`,{}, {params:{parentesco}});}
  revokeGuardianLink(guardianId:number,studentId:number){return this.http.patch(`${this.base}/guardians/${guardianId}/link/${studentId}/revoke`,{});}
  myChildren(){return this.http.get<any[]>(`${this.base}/guardians/me/children`);}
  childSummary(dni:string){return this.http.get<any>(`${this.base}/guardians/me/children/dni/${dni}/summary`);}
}
