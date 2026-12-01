package bank;

import static org.junit.jupiter.api.Assertions.*;

import bank.rule.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RuleTest {
    @Test
    void percentageInterest_roundsHalfUpToTwoDecimals() {
        InterestPolicy p = new PercentageInterestPolicy(new BigDecimal("0.005"));
        assertEquals(0, new BigDecimal("0.51").compareTo(p.monthlyInterest(new BigDecimal("101"))));
    }

    @Test
    void percentageInterest_negativeRate_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> new PercentageInterestPolicy(new BigDecimal("-0.1")));
    }

    @Test
    void overdraftRule_negativeLimit_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> new OverdraftRule(new BigDecimal("-1")));
    }

    @Test
    void monthlyWithdrawalLimitRule_zeroLimit_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> new MonthlyWithdrawalLimitRule(0));
    }
}
