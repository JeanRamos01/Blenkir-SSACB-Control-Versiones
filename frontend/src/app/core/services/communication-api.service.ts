import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Injectable({providedIn:'root'})
export class CommunicationApiService {
  private http=inject(HttpClient);
  private base=`${environment.apiBaseUrl}/api`;
  notifications(){return this.http.get<any[]>(`${this.base}/notifications`);}
  postNotification(x:any){return this.http.post<any>(`${this.base}/notifications`,x);}
  updateNotification(id:number,x:any){return this.http.put<any>(`${this.base}/notifications/${id}`,x);}
  deleteNotification(id:number){return this.http.delete(`${this.base}/notifications/${id}`);}
  markNotificationRead(id:number){return this.http.post<any>(`${this.base}/notifications/${id}/read`,{});}
}
