package pe.edu.blenkir.ssacb.academic;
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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/academic/corrections")
public class AcademicCorrectionController {
    private final AcademicCorrectionService service;

    public AcademicCorrectionController(AcademicCorrectionService service) {
        this.service = service;
    }

    public record NumericRequest(@NotNull Long gradeId,
                                 @NotBlank String proposedValue,
                                 @NotBlank String reason) {}
    public record CompetencyRequest(@NotNull Long resultId,
                                    @NotBlank String proposedValue,
                                    @NotBlank String reason) {}
    public record ReviewRequest(String response) {}

    @PostMapping("/numeric")
    @PreAuthorize("hasRole('DOCENTE')")
    public AcademicCorrectionRequest numeric(@Valid @RequestBody NumericRequest request,
                                             Authentication authentication) {
        return service.requestNumericCorrection(request.gradeId(), request.proposedValue(),
                request.reason(), authentication.getName());
    }

    @PostMapping("/competency")
    @PreAuthorize("hasRole('DOCENTE')")
    public AcademicCorrectionRequest competency(@Valid @RequestBody CompetencyRequest request,
                                                Authentication authentication) {
        return service.requestCompetencyCorrection(request.resultId(), request.proposedValue(),
                request.reason(), authentication.getName());
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('DOCENTE')")
    public Page<AcademicCorrectionRequest> mine(Authentication authentication,
                                                 @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return service.mine(authentication.getName(), pageable);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Page<AcademicCorrectionRequest> pending(@PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return service.pending(pageable);
    }

    @PostMapping("/{requestId}/approve")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicCorrectionRequest approve(@PathVariable Long requestId,
                                             @RequestBody(required=false) ReviewRequest request,
                                             Authentication authentication) {
        return service.approve(requestId, request == null ? null : request.response(), authentication.getName());
    }

    @PostMapping("/{requestId}/reject")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AcademicCorrectionRequest reject(@PathVariable Long requestId,
                                            @RequestBody(required=false) ReviewRequest request,
                                            Authentication authentication) {
        return service.reject(requestId, request == null ? null : request.response(), authentication.getName());
    }

    @GetMapping("/history")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','DOCENTE')")
    public Page<AcademicHistory> history(@RequestParam String recordType,
                                         @RequestParam Long recordId,
                                         @PageableDefault(size = 20, sort = "eventAt") Pageable pageable) {
        return service.history(recordType.toUpperCase(), recordId, pageable);
    }
}
