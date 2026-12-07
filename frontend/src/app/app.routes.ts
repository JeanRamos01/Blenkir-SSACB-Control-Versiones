import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/role.guard';
import { LoginComponent } from './features/auth/login.component';
import { LayoutComponent } from './layout/layout.component';
import { DashboardComponent } from './features/dashboard/dashboard.component';
import { StudentsComponent } from './features/students/students.component';
import { StudentRecordsComponent } from './features/students/student-records.component';
import { StudentPortalComponent } from './features/students/student-portal.component';
import { TeachersComponent } from './features/teachers/teachers.component';
import { CoursesComponent } from './features/courses/courses.component';
import { CurriculumComponent } from './features/courses/curriculum.component';
import { EvaluationsComponent } from './features/evaluation/evaluations.component';
import { GradesComponent } from './features/evaluation/grades.component';
import { CompetenciesComponent } from './features/evaluation/competencies.component';
import { AttendanceComponent } from './features/attendance/attendance.component';
import { GuardiansComponent } from './features/guardians/guardians.component';
import { GuardianPortalComponent } from './features/guardians/guardian-portal.component';
import { ReportsComponent } from './features/reports/reports.component';
import { AuditComponent } from './features/reports/audit.component';
import { SiagieComponent } from './features/reports/siagie.component';
import { EnrollmentsComponent } from './features/enrollment/enrollments.component';
import { SchedulesComponent } from './features/schedule/schedules.component';
import { SchoolCalendarComponent } from './features/calendar/school-calendar.component';
import { StaffComponent } from './features/staff/staff.component';
import { TreasuryComponent } from './features/finance/treasury.component';
import { CashComponent } from './features/finance/cash.component';
import { NotificationsComponent } from './features/communication/notifications.component';
import { AcademicAlertsComponent } from './features/academic/academic-alerts.component';
import { AcademicPeriodsComponent } from './features/academic/academic-periods.component';
import { AcademicPeriodSubmissionComponent } from './features/academic/academic-period-submission.component';
import { AcademicCorrectionsComponent } from './features/academic/academic-corrections.component';
import { PedagogyComponent } from './features/academic/pedagogy.component';
import { UserManagementComponent } from './features/identity/user-management.component';
import { HomeComponent } from './pages/home/home.component';
import { InstitutionalManagementComponent } from './features/institutional/institutional-management.component';

export const routes: Routes = [
  // Página institucional pública
  {
    path: '',
    component: HomeComponent,
    pathMatch: 'full'
  },

  // Inicio de sesión
  {
    path: 'login',
    component: LoginComponent
  },
  {
    path: '', component: LayoutComponent, canActivate: [authGuard], children: [
      { path: 'dashboard', component: DashboardComponent },
      { path: 'students', component: StudentsComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR'] } },
      { path: 'user-management', component: UserManagementComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR'] } },
      { path: 'academic-alerts', component: AcademicAlertsComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'DOCENTE'] } },
      { path: 'academic-periods', component: AcademicPeriodsComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR'] } },
      { path: 'period-submission', component: AcademicPeriodSubmissionComponent, canActivate: [roleGuard], data: { roles: ['DOCENTE'] } },
      { path: 'academic-corrections', component: AcademicCorrectionsComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'DOCENTE'] } },
      { path: 'pedagogy', component: PedagogyComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'DOCENTE'] } },
      { path: 'calendar', component: SchoolCalendarComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'SECRETARIA', 'DOCENTE', 'ESTUDIANTE'] } },
      { path: 'teachers', component: TeachersComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR'] } },
      { path: 'courses', component: CoursesComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'DOCENTE', 'SECRETARIA'] } },
      { path: 'evaluations', component: EvaluationsComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'DOCENTE'] } },
      { path: 'grades', component: GradesComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'DOCENTE'] } },
      { path: 'attendance', component: AttendanceComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'DOCENTE'] } },
      { path: 'guardians', component: GuardiansComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR'] } },
      { path: 'student', pathMatch: 'full', redirectTo: '/student/profile' },
      { path: 'student/profile', component: StudentPortalComponent, canActivate: [roleGuard], data: { roles: ['ESTUDIANTE'], section: 'profile' } },
      { path: 'student/courses', component: StudentPortalComponent, canActivate: [roleGuard], data: { roles: ['ESTUDIANTE'], section: 'courses' } },
      { path: 'student/grades', component: StudentPortalComponent, canActivate: [roleGuard], data: { roles: ['ESTUDIANTE'], section: 'grades' } },
      { path: 'student/attendance', component: StudentPortalComponent, canActivate: [roleGuard], data: { roles: ['ESTUDIANTE'], section: 'attendance' } },
      { path: 'guardian', component: GuardianPortalComponent, canActivate: [roleGuard], data: { roles: ['APODERADO'] } },
      { path: 'reports', component: ReportsComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'DOCENTE'] } },
      { path: 'enrollments', component: EnrollmentsComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'SECRETARIA'] } },
      { path: 'curriculum', component: CurriculumComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR'] } },
      { path: 'schedules', component: SchedulesComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'SECRETARIA', 'DOCENTE', 'ESTUDIANTE'] } },
      { path: 'staff', component: StaffComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR'] } },
      { path: 'treasury', component: TreasuryComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'SECRETARIA'] } },
      { path: 'cash', component: CashComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'SECRETARIA'] } },
      { path: 'notifications', component: NotificationsComponent },
      { path: 'institutional', component: InstitutionalManagementComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'SECRETARIA', 'DOCENTE'] } },
      { path: 'audit', component: AuditComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR'] } },
      { path: 'siagie', component: SiagieComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'SECRETARIA'] } },
      { path: 'competencies', component: CompetenciesComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'DOCENTE'] } },
      { path: 'student-records', component: StudentRecordsComponent, canActivate: [roleGuard], data: { roles: ['ADMINISTRADOR', 'DOCENTE'] } },
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' }
    ]
  },
  { path: '**', redirectTo: '' }
];
