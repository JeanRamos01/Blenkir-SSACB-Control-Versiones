package pe.edu.blenkir.ssacb.period;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/academic-periods")
@PreAuthorize("hasRole('DOCENTE')")
public class AcademicPeriodSubmissionController {
    private final AcademicPeriodWorkflowService workflow;

    public AcademicPeriodSubmissionController(AcademicPeriodWorkflowService workflow) {
        this.workflow=workflow;
    }

    @PostMapping("/{periodId}/courses/{courseId}/submit")
    public AcademicPeriodWorkflowService.SubmissionDto submit(@PathVariable Long periodId,
            @PathVariable Long courseId,Authentication authentication) {
        return workflow.submitCourse(periodId,courseId,authentication);
    }

    @GetMapping("/{periodId}/submissions/mine")
    public List<AcademicPeriodWorkflowService.SubmissionStatusDto> mySubmissions(
            @PathVariable Long periodId,Authentication authentication) {
        return workflow.mySubmissions(periodId,authentication);
    }
}
