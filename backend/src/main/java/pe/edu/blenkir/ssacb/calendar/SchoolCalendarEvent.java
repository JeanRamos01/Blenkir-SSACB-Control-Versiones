package pe.edu.blenkir.ssacb.calendar;
import pe.edu.blenkir.ssacb.config.*;
import pe.edu.blenkir.ssacb.security.*;
import pe.edu.blenkir.ssacb.common.*;
import pe.edu.blenkir.ssacb.identity.*;
import pe.edu.blenkir.ssacb.student.*;
import pe.edu.blenkir.ssacb.guardian.*;
import pe.edu.blenkir.ssacb.staff.*;
import pe.edu.blenkir.ssacb.academic.*;
import pe.edu.blenkir.ssacb.year.*;
import pe.edu.blenkir.ssacb.period.*;
import pe.edu.blenkir.ssacb.course.*;
import pe.edu.blenkir.ssacb.enrollment.*;
import pe.edu.blenkir.ssacb.evaluation.*;
import pe.edu.blenkir.ssacb.grade.*;
import pe.edu.blenkir.ssacb.competency.*;
import pe.edu.blenkir.ssacb.attendance.*;
import pe.edu.blenkir.ssacb.schedule.*;
import pe.edu.blenkir.ssacb.calendar.*;
import pe.edu.blenkir.ssacb.finance.*;
import pe.edu.blenkir.ssacb.communication.*;
import pe.edu.blenkir.ssacb.reporting.*;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import pe.edu.blenkir.ssacb.year.AcademicYear;

import java.time.LocalDate;

@Entity
@Table(name = "school_calendar_events")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SchoolCalendarEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false,length=160)
    private String title;

    @Column(length=2000)
    private String description;

    @Column(name="event_type",nullable=false,length=40)
    private String eventType;

    @Column(name="start_date",nullable=false)
    private LocalDate startDate;

    @Column(name="end_date",nullable=false)
    private LocalDate endDate;

    @Column(name="all_day",nullable=false)
    @Builder.Default
    private boolean allDay=true;

    @Column(name="created_by",length=80)
    private String createdBy;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="academic_year_id")
    @JsonIgnore
    private AcademicYear academicYear;
}
