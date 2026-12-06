package com.volunteerhub.util;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
class FinanceValidationTest {
    @Test void acceptsWholeDongAtBothBoundaries() {
        assertEquals(BigDecimal.ONE,FinanceValidation.amount("1"));
        assertEquals(new BigDecimal("999999999999999"),FinanceValidation.amount("999999999999999"));
    }
    @Test void rejectsInvalidAndOverflowAmounts() {
        for (String input : new String[]{null,"","0","-1","1.5","1e4","1,000","1000000000000000","NaN"})
            assertThrows(BusinessException.class,()->FinanceValidation.amount(input),String.valueOf(input));
    }
    @Test void validatesIdsAndTextLength() {
        for (String input : new String[]{null,"0","-1","abc","9223372036854775808"})
            assertThrows(BusinessException.class,()->FinanceValidation.id(input));
        assertThrows(BusinessException.class,()->FinanceValidation.text(" ",200,true));
        assertThrows(BusinessException.class,()->FinanceValidation.text("a".repeat(501),500,false));
        assertEquals("",FinanceValidation.text(null,500,false));
    }
    @Test void rejectsFutureAndImpossibleDates() {
        assertEquals(LocalDate.of(2026,1,2),FinanceValidation.spentDate("2026-01-02"));
        for (String input : new String[]{null,"2026-02-30","9999-01-01","0001-01-01"})
            assertThrows(BusinessException.class,()->FinanceValidation.spentDate(input));
    }
}
