package bank.account;

import bank.core.Customer;
import bank.rule.OverdraftRule;
import bank.rule.PercentageInterestPolicy;
import java.math.BigDecimal;
import java.util.List;

/** Checking: overdraft up to 500, unlimited withdrawals, 0.1% monthly interest. */
public class CheckingAccount extends Account {
    public static final BigDecimal OVERDRAFT_LIMIT = new BigDecimal("500");
    public static final BigDecimal MONTHLY_RATE = new BigDecimal("0.001");

    public CheckingAccount(String id, Customer owner) {
        super(id, owner, AccountType.CHECKING,
                List.of(new OverdraftRule(OVERDRAFT_LIMIT)),
                new PercentageInterestPolicy(MONTHLY_RATE));
    }
}
