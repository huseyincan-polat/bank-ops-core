package bank.account;

import bank.core.Customer;
import bank.rule.MonthlyWithdrawalLimitRule;
import bank.rule.OverdraftRule;
import bank.rule.PercentageInterestPolicy;
import java.math.BigDecimal;
import java.util.List;

/** Savings: no overdraft, at most 3 withdrawals per month, 0.5% monthly interest. */
public class SavingsAccount extends Account {
    public static final int MAX_WITHDRAWALS_PER_MONTH = 3;
    public static final BigDecimal MONTHLY_RATE = new BigDecimal("0.005");

    public SavingsAccount(String id, Customer owner) {
        super(id, owner, AccountType.SAVINGS,
                List.of(new OverdraftRule(BigDecimal.ZERO),
                        new MonthlyWithdrawalLimitRule(MAX_WITHDRAWALS_PER_MONTH)),
                new PercentageInterestPolicy(MONTHLY_RATE));
    }
}
