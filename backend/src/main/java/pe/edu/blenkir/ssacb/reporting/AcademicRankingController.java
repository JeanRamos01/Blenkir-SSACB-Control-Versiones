package pe.edu.blenkir.ssacb.reporting;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports/ranking")
@Validated
@PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
public class AcademicRankingController {
    private final AcademicRankingService rankings;

    public AcademicRankingController(AcademicRankingService rankings) {
        this.rankings = rankings;
    }

    @GetMapping
    public AcademicRankingService.RankingResponse ranking(
            @RequestParam Long academicYearId,
            @RequestParam(required = false) Long periodId,
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String section,
            @RequestParam(required = false) Long courseId,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int size,
            Authentication authentication) {
        boolean teacher = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_DOCENTE"));
        boolean maySeeDni = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMINISTRADOR"));
        return rankings.rank(academicYearId, periodId, grade, section, courseId,
                authentication.getName(), teacher, maySeeDni, page, size);
    }
}
