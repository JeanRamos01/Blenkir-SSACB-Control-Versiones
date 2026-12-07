package pe.edu.blenkir.ssacb.finance;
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
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.blenkir.ssacb.common.ConflictException;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/finance")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','SECRETARIA')")
public class FinanceController {
    private final PaymentConceptRepository concepts;
    private final StudentChargeRepository charges;
    private final StudentPaymentRepository payments;
    private final CashEntryRepository cash;
    private final StudentRepository students;
    private final AuditService audit;
    public FinanceController(PaymentConceptRepository concepts,StudentChargeRepository charges,StudentPaymentRepository payments,
      CashEntryRepository cash,StudentRepository students,AuditService audit){
        this.concepts=concepts;this.charges=charges;this.payments=payments;this.cash=cash;this.students=students;this.audit=audit;
    }
    public record ConceptInput(@NotBlank @Size(max=70) String nombre,@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal importe){}
    public record ChargeInput(@NotNull Long estudianteId,@NotNull Long conceptoId,@NotBlank @Size(max=50) String periodo,@NotNull LocalDate vencimiento){}
    public record PaymentInput(@NotNull Long cuentaId,@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal importe,@NotBlank String medio,@Size(max=100) String referencia){}
    public record CashInput(@NotBlank String tipo,@NotBlank @Size(max=160) String concepto,@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal importe){}
    public record ConceptDto(Long id,String nombre,BigDecimal importe,boolean activo){}
    public record ChargeDto(Long id,Long estudianteId,String estudiante,Long conceptoId,String concepto,String periodo,LocalDate vencimiento,BigDecimal importe,BigDecimal pagado,BigDecimal saldo,String estado){}
    public record PaymentDto(Long id,Long cuentaId,BigDecimal importe,String medio,LocalDateTime fecha,String registradoPor,String referencia,boolean reversed,LocalDateTime reversedAt,String reversedBy,String reversalReason){}
    public record CashDto(Long id,LocalDateTime fecha,String tipo,String concepto,BigDecimal importe,String usuario,Long pagoId){}
    public record CashSummary(BigDecimal ingresos,BigDecimal egresos,BigDecimal saldo,List<CashDto> movimientos){}
    public record ReversalInput(@NotBlank @Size(max=1000) String reason){}
    static ConceptDto dto(PaymentConcept c){return new ConceptDto(c.getId(),c.getNombre(),c.getImporte(),c.isActivo());}
    static ChargeDto dto(StudentCharge c){var s=c.getStudent();var balance=c.getImporte().subtract(c.getPagado());
        String estado=balance.signum()==0?"PAGADO":c.getPagado().signum()>0?"PARCIAL":c.getVencimiento().isBefore(LocalDate.now())?"VENCIDO":"PENDIENTE";
        return new ChargeDto(c.getId(),s.getId(),s.getNombres()+" "+s.getApellidos(),c.getConcept().getId(),c.getConcept().getNombre(),c.getPeriodo(),c.getVencimiento(),c.getImporte(),c.getPagado(),balance,estado);
    }
    static PaymentDto dto(StudentPayment p){return new PaymentDto(p.getId(),p.getCharge().getId(),p.getImporte(),p.getMedio(),p.getFecha(),p.getRegistradoPor(),p.getReferencia(),p.isReversed(),p.getReversedAt(),p.getReversedBy(),p.getReversalReason());}
    static CashDto dto(CashEntry x){return new CashDto(x.getId(),x.getFecha(),x.getTipo(),x.getConcepto(),x.getImporte(),x.getUsuario(),x.getPayment()==null?null:x.getPayment().getId());}

    @GetMapping("/concepts") @Transactional(readOnly=true)
    public List<ConceptDto> concepts(){return concepts.findAll().stream().map(FinanceController::dto).toList();}

    @PostMapping("/concepts") @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public ConceptDto createConcept(@Valid @RequestBody ConceptInput r,Authentication auth){
        if(concepts.findAll().stream().anyMatch(c->c.getNombre().equalsIgnoreCase(r.nombre().trim())))
            throw new IllegalArgumentException("Ya existe un concepto con ese nombre");
        var c=concepts.save(Objects.requireNonNull(
                PaymentConcept.builder().nombre(r.nombre().trim()).importe(r.importe()).build()));
        audit.log(auth.getName(),"CREAR","CONCEPTO_COBRO",c.getId());return dto(c);
    }

    @PutMapping("/concepts/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public ConceptDto updateConcept(@PathVariable Long id,@Valid @RequestBody ConceptInput r,Authentication auth){
        var concept=concepts.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Concepto no encontrado"));
        if(concepts.findAll().stream().anyMatch(c->!Objects.equals(c.getId(),id)&&c.getNombre().equalsIgnoreCase(r.nombre().trim())))
            throw new IllegalArgumentException("Ya existe un concepto con ese nombre");
        var before=Map.of("nombre",concept.getNombre(),"importe",concept.getImporte());
        concept.setNombre(r.nombre().trim());concept.setImporte(r.importe());
        audit.logChange(auth.getName(),"ACTUALIZAR","CONCEPTO_COBRO",id,before,
                Map.of("nombre",concept.getNombre(),"importe",concept.getImporte()),null,auth.getName());
        return dto(concepts.save(concept));
    }

    @PatchMapping("/concepts/{id}/status") @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public ConceptDto conceptStatus(@PathVariable Long id,@RequestParam boolean active,Authentication auth){
        var concept=concepts.findById(Objects.requireNonNull(id))
                .orElseThrow(()->new IllegalArgumentException("Concepto no encontrado"));
        boolean previous=concept.isActivo();
        concept.setActivo(active);
        audit.logChange(auth.getName(),active?"ACTIVAR":"DESACTIVAR","CONCEPTO_COBRO",id,
                Map.of("activo",previous),Map.of("activo",active),null,auth.getName());
        return dto(concepts.save(concept));
    }

    @GetMapping("/charges") @Transactional
    public List<ChargeDto> charges(Authentication authentication){
        var result=charges.findAll().stream().map(FinanceController::dto).toList();
        audit.logChange(authentication.getName(),"CONSULTAR_CUENTAS","CUENTA_COBRO","LISTA",null,
                Map.of("registros",result.size()),null,null);
        return result;
    }

    @PostMapping("/charges") @Transactional
    public ChargeDto createCharge(@Valid @RequestBody ChargeInput r,Authentication auth){
        var s=students.findById(Objects.requireNonNull(r.estudianteId()))
                .orElseThrow(()->new IllegalArgumentException("Estudiante no encontrado"));
        var c=concepts.findById(Objects.requireNonNull(r.conceptoId()))
                .orElseThrow(()->new IllegalArgumentException("Concepto no encontrado"));
        if(!s.isActivo()||!c.isActivo())throw new IllegalArgumentException("Estudiante o concepto inactivo");
        if(charges.findAll().stream().anyMatch(x->Objects.equals(x.getStudent().getId(),r.estudianteId())
                &&Objects.equals(x.getConcept().getId(),r.conceptoId())&&x.getPeriodo().equals(r.periodo())))
            throw new IllegalArgumentException("Ya existe una cuenta para este estudiante, concepto y periodo");
        var charge=charges.save(Objects.requireNonNull(StudentCharge.builder().student(s).concept(c)
            .importe(c.getImporte()).pagado(BigDecimal.ZERO).periodo(r.periodo())
            .vencimiento(r.vencimiento()).build()));
        audit.logChange(auth.getName(),"CREAR","CUENTA_COBRO",charge.getId(),null,
                Map.of("estudianteId",s.getId(),"conceptoId",c.getId(),"importe",charge.getImporte(),
                        "pagado",charge.getPagado(),"periodo",charge.getPeriodo()),null,auth.getName());
        return dto(charge);
    }

    @GetMapping("/payments") @Transactional
    public List<PaymentDto> payments(Authentication authentication){
        var result=payments.findAll().stream().map(FinanceController::dto).toList();
        audit.logChange(authentication.getName(),"CONSULTAR_PAGOS","PAGO","LISTA",null,
                Map.of("registros",result.size()),null,null);
        return result;
    }

    @PostMapping("/payments") @Transactional
    public PaymentDto pay(@RequestHeader("Idempotency-Key") String idempotencyKey,
                          @Valid @RequestBody PaymentInput r,Authentication auth){
        if(idempotencyKey==null||idempotencyKey.isBlank()||idempotencyKey.length()>80)
            throw new IllegalArgumentException("La clave de idempotencia es obligatoria y no debe superar 80 caracteres.");
        PaymentDto replay=findPaymentReplay(idempotencyKey,r,auth);
        if(replay!=null)return replay;
        var charge=charges.lockById(r.cuentaId()).orElseThrow(()->new IllegalArgumentException("Cuenta no encontrada"));
        replay=findPaymentReplay(idempotencyKey,r,auth);
        if(replay!=null)return replay;
        var amount=r.importe().setScale(2,java.math.RoundingMode.UNNECESSARY);
        if(amount.compareTo(charge.getImporte().subtract(charge.getPagado()))>0)throw new IllegalArgumentException("El pago supera el saldo pendiente");
        if(!Set.of("EFECTIVO","TRANSFERENCIA","TARJETA","YAPE","PLIN").contains(r.medio()))throw new IllegalArgumentException("Medio de pago inválido");
        var previousPaid=charge.getPagado();
        charge.setPagado(charge.getPagado().add(amount));charges.save(charge);
        var payment=payments.save(Objects.requireNonNull(StudentPayment.builder().charge(charge)
             .importe(amount).medio(r.medio()).referencia(r.referencia()).registradoPor(auth.getName())
             .fecha(LocalDateTime.now()).idempotencyKey(idempotencyKey).build()));
        cash.save(Objects.requireNonNull(CashEntry.builder().fecha(payment.getFecha()).tipo("INGRESO")
             .concepto("Cobro "+charge.getConcept().getNombre()).importe(amount).usuario(auth.getName())
             .payment(payment).build()));
        audit.logChange(auth.getName(),"REGISTRAR_PAGO","PAGO",payment.getId(),
                Map.of("cuentaId",charge.getId(),"pagado",previousPaid),
                Map.of("cuentaId",charge.getId(),"importe",payment.getImporte(),
                        "pagado",charge.getPagado(),"movimientoCaja","INGRESO"),null,auth.getName());
        return dto(payment);
    }

    private PaymentDto findPaymentReplay(String idempotencyKey,PaymentInput request,Authentication auth){
        return payments.findByIdempotencyKey(idempotencyKey).map(existing->{
            boolean sameOperation=existing.getRegistradoPor().equals(auth.getName())
                    &&Objects.equals(existing.getCharge().getId(),request.cuentaId())
                    &&existing.getImporte().compareTo(request.importe())==0
                    &&existing.getMedio().equals(request.medio())
                    &&Objects.equals(existing.getReferencia(),request.referencia());
            if(!sameOperation)
                throw new ConflictException("La clave de idempotencia ya se utilizó para otra operación.");
            return dto(existing);
        }).orElse(null);
    }

    @PostMapping("/payments/{id}/reverse")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public PaymentDto reversePayment(@PathVariable Long id,
                                     @Valid @RequestBody ReversalInput request,
                                     Authentication auth) {
        var payment=payments.lockById(id)
                .orElseThrow(()->new IllegalArgumentException("Pago no encontrado."));
        if(payment.isReversed())
            throw new IllegalArgumentException("El pago ya fue revertido.");
        var charge=charges.lockById(payment.getCharge().getId())
                .orElseThrow(()->new IllegalArgumentException("Cuenta no encontrada."));
        var previousPaid=charge.getPagado();
        charge.setPagado(charge.getPagado().subtract(payment.getImporte()));
        if(charge.getPagado().signum()<0)
            throw new IllegalStateException("Reversión inconsistente con el saldo.");
        charges.save(charge);
        payment.setReversed(true);
        payment.setReversedAt(LocalDateTime.now());
        payment.setReversedBy(auth.getName());
        payment.setReversalReason(request.reason().trim());
        payments.save(payment);
        cash.save(Objects.requireNonNull(CashEntry.builder()
                .fecha(LocalDateTime.now()).tipo("EGRESO")
                .concepto("Reversión cobro "+charge.getConcept().getNombre())
                .importe(payment.getImporte()).usuario(auth.getName())
                .payment(payment).build()));
        audit.logChange(auth.getName(),"REVERSAR_PAGO","PAGO",payment.getId(),
                Map.of("cuentaId",charge.getId(),"pagado",previousPaid,"reversed",false),
                Map.of("cuentaId",charge.getId(),"importeRevertido",payment.getImporte(),
                        "pagado",charge.getPagado(),"reversed",true),
                request.reason().trim(),auth.getName());
        return dto(payment);
    }

    @GetMapping("/cash") @Transactional
    public CashSummary cash(Authentication authentication){
        var all=cash.findAll();var income=BigDecimal.ZERO;var expense=BigDecimal.ZERO;
        for(var c:all){if(c.getTipo().equals("INGRESO"))income=income.add(c.getImporte());else expense=expense.add(c.getImporte());}
        var result=new CashSummary(income,expense,income.subtract(expense),all.stream()
                .sorted(Comparator.comparing((CashEntry entry)->Objects.requireNonNull(entry).getFecha()).reversed())
                .map(FinanceController::dto).toList());
        audit.logChange(authentication.getName(),"CONSULTAR_CAJA","CAJA","RESUMEN",null,
                Map.of("registros",all.size()),null,null);
        return result;
    }

    @PostMapping("/cash") @PreAuthorize("hasRole('ADMINISTRADOR')") @Transactional
    public CashDto manualEntry(@Valid @RequestBody CashInput r,Authentication auth){
        if(!Set.of("INGRESO","EGRESO").contains(r.tipo()))throw new IllegalArgumentException("Tipo de movimiento inválido");
        var entry=cash.save(Objects.requireNonNull(CashEntry.builder().tipo(r.tipo()).concepto(r.concepto())
               .importe(r.importe()).fecha(LocalDateTime.now()).usuario(auth.getName()).build()));
        audit.log(auth.getName(),"REGISTRAR_MOVIMIENTO","CAJA",entry.getId());return dto(entry);
    }
}
