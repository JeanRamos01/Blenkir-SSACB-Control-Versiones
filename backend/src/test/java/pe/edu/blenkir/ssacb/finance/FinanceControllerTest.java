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

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FinanceControllerTest {
    private final PaymentConceptRepository concepts=mock(PaymentConceptRepository.class);
    private final StudentChargeRepository charges=mock(StudentChargeRepository.class);
    private final List<StudentPayment> savedPayments=new ArrayList<>();
    private final StudentPaymentRepository payments=mock(StudentPaymentRepository.class,invocation->{
        if("save".equals(invocation.getMethod().getName())){
            StudentPayment payment=Objects.requireNonNull(invocation.getArgument(0));
            payment.setId(21L);
            savedPayments.add(payment);
            return payment;
        }
        return RETURNS_DEFAULTS.answer(invocation);
    });
    private final List<CashEntry> savedCashEntries=new ArrayList<>();
    private final CashEntryRepository cash=mock(CashEntryRepository.class,invocation->{
        if("save".equals(invocation.getMethod().getName())){
            CashEntry entry=Objects.requireNonNull(invocation.getArgument(0));
            savedCashEntries.add(entry);
            return entry;
        }
        return RETURNS_DEFAULTS.answer(invocation);
    });
    private final StudentRepository students=mock(StudentRepository.class);
    private final AuditService audit=mock(AuditService.class);
    private final FinanceController controller=new FinanceController(concepts,charges,payments,cash,students,audit);
    private final UsernamePasswordAuthenticationToken auth=new UsernamePasswordAuthenticationToken("secretaria",null);

    private StudentCharge pending(){
        return StudentCharge.builder().id(5L).importe(new BigDecimal("50.00"))
            .pagado(BigDecimal.ZERO).periodo("2026-10").vencimiento(LocalDate.now().plusDays(10))
            .concept(PaymentConcept.builder().id(2L).nombre("Pensión").importe(new BigDecimal("50.00")).build())
            .student(Student.builder().id(3L).nombres("Alumno").apellidos("Blenkir").build()).build();
    }

    @SuppressWarnings("null")
    @Test void rejectsPaymentsAboveBalanceWithoutChangingCash(){
        when(charges.lockById(5L)).thenReturn(Optional.of(pending()));
        var request=new FinanceController.PaymentInput(5L,new BigDecimal("50.01"),"EFECTIVO",null);
        assertThrows(IllegalArgumentException.class,()->controller.pay(
                "c4d2cf13-0df8-49e1-9c0a-fb0e8ec08cde",request,auth));
        verify(payments,times(2)).findByIdempotencyKey("c4d2cf13-0df8-49e1-9c0a-fb0e8ec08cde");
        verify(payments,never()).save(any());
        verify(charges).lockById(5L);
        verifyNoInteractions(cash);
    }

    @Test void recordsPaymentAndCashInSameOperation(){
        var item=pending();when(charges.lockById(5L)).thenReturn(Optional.of(item));
        var receipt=controller.pay("c4d2cf13-0df8-49e1-9c0a-fb0e8ec08cde",
                new FinanceController.PaymentInput(5L,new BigDecimal("20.00"),"YAPE","OP123"),auth);
        assertEquals(new BigDecimal("20.00"),receipt.importe());
        assertEquals(new BigDecimal("20.00"),item.getPagado());
        assertEquals(1,savedPayments.size());
        assertEquals(21L,savedPayments.get(0).getId());
        assertEquals(1,savedCashEntries.size());
        var entry=savedCashEntries.get(0);
        assertEquals(21L,entry.getPayment().getId());
        assertEquals("INGRESO",entry.getTipo());
        assertEquals(0,new BigDecimal("20.00").compareTo(entry.getImporte()));
        assertEquals("c4d2cf13-0df8-49e1-9c0a-fb0e8ec08cde",savedPayments.get(0).getIdempotencyKey());
    }

    @Test void reversesPaymentWithoutDeletingItAndAdjustsCharge(){
        var charge=pending();
        charge.setPagado(new BigDecimal("20.00"));
        var payment=StudentPayment.builder().id(21L).charge(charge)
                .importe(new BigDecimal("20.00")).medio("YAPE").registradoPor("secretaria")
                .fecha(java.time.LocalDateTime.now()).build();
        when(payments.lockById(21L)).thenReturn(Optional.of(payment));
        when(charges.lockById(5L)).thenReturn(Optional.of(charge));

        var reversed=controller.reversePayment(21L,
                new FinanceController.ReversalInput("Error de digitación"),auth);

        assertTrue(reversed.reversed());
        assertEquals(0,BigDecimal.ZERO.compareTo(charge.getPagado()));
        assertEquals("secretaria",payment.getReversedBy());
        assertEquals("Error de digitación",payment.getReversalReason());
        assertEquals(1,savedCashEntries.size());
        assertEquals("EGRESO",savedCashEntries.get(0).getTipo());
    }

    @Test void replaysTheSamePaymentForAnIdempotencyKey(){
        var charge=pending();
        var payment=StudentPayment.builder().id(21L).charge(charge).importe(new BigDecimal("20.00"))
                .medio("YAPE").referencia("OP123").registradoPor("secretaria")
                .idempotencyKey("c4d2cf13-0df8-49e1-9c0a-fb0e8ec08cde").build();
        when(payments.findByIdempotencyKey(payment.getIdempotencyKey())).thenReturn(Optional.of(payment));
        var result=controller.pay(payment.getIdempotencyKey(),
                new FinanceController.PaymentInput(5L,new BigDecimal("20.00"),"YAPE","OP123"),auth);
        assertEquals(21L,result.id());
        verifyNoInteractions(charges,cash);
    }

    @Test void rejectsReusingAnIdempotencyKeyForAnotherRequest(){
        var charge=pending();
        var payment=StudentPayment.builder().id(21L).charge(charge).importe(new BigDecimal("20.00"))
                .medio("YAPE").referencia("OP123").registradoPor("secretaria")
                .idempotencyKey("c4d2cf13-0df8-49e1-9c0a-fb0e8ec08cde").build();
        when(payments.findByIdempotencyKey(payment.getIdempotencyKey())).thenReturn(Optional.of(payment));
        assertThrows(pe.edu.blenkir.ssacb.common.ConflictException.class,()->controller.pay(
                payment.getIdempotencyKey(),
                new FinanceController.PaymentInput(5L,new BigDecimal("19.00"),"YAPE","OP123"),auth));
        verifyNoInteractions(charges,cash);
    }
}
