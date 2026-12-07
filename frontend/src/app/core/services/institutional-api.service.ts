import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class InstitutionalApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  students(){return this.http.get<any[]>(`${this.base}/students`);}
  documents(studentId?:number){let params=new HttpParams();if(studentId)params=params.set('studentId',studentId);return this.http.get<any[]>(`${this.base}/academic-documents`,{params});}
  issueDocument(studentId:number,type:string){return this.http.post<any>(`${this.base}/academic-documents`,{studentId,type});}
  verificationUrl(code:string){return `${environment.apiBaseUrl}/api/academic-documents/verify/${encodeURIComponent(code)}`;}
  procedures(studentId?:number){let params=new HttpParams();if(studentId)params=params.set('studentId',studentId);return this.http.get<any[]>(`${this.base}/student-procedures`,{params});}
  createProcedure(value:any){return this.http.post<any>(`${this.base}/student-procedures`,value);}
  updateProcedure(id:number,value:any){return this.http.patch<any>(`${this.base}/student-procedures/${id}/status`,value);}
  incidents(){return this.http.get<any[]>(`${this.base}/school-incidents`);}
  createIncident(value:any){return this.http.post<any>(`${this.base}/school-incidents`,value);}
  updateIncident(id:number,value:any){return this.http.patch<any>(`${this.base}/school-incidents/${id}/status`,value);}
  institution(){return this.http.get<any>(`${this.base}/institution`);}
  updateInstitution(value:any){return this.http.put<any>(`${this.base}/institution`,value);}
}
